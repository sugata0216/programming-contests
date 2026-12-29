package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.dto.TournamentHistoryDetailDto;
import com.example.programmingcontests.dto.TournamentQuestionDto;
import com.example.programmingcontests.exception.TournamentHistoryNotFoundException;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.RankingViewModel;
import com.example.programmingcontests.viewmodel.TournamentHistoryDetailViewModel;
import com.example.programmingcontests.viewmodel.TournamentQuestionViewModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {
    @Mock
    private TournamentRepository tournamentRepository;

    @InjectMocks
    private HistoryService historyService;

    private static int currentYear() {
        return LocalDate.now(ZoneId.of("Asia/Tokyo")).getYear();
    }

    @Test
    void parseSelectableYear_selectableYear_returnsYear() {
        int year = currentYear() - 3;

        assertEquals(year, historyService.parseSelectableYear(String.valueOf(year)));
    }

    @Test
    void parseSelectableYear_yearOutOfRange_returnsNull() {
        assertNull(historyService.parseSelectableYear(String.valueOf(currentYear() - 4)));
    }

    @Test
    void parseSelectableYear_nonNumeric_returnsNull() {
        assertNull(historyService.parseSelectableYear("abc"));
    }

    @Test
    void parseSelectableYear_tooLargeNumber_returnsNull() {
        assertNull(historyService.parseSelectableYear("99999999999"));
    }

    @Test
    void parseSelectableYear_empty_returnsNull() {
        assertNull(historyService.parseSelectableYear(""));
    }

    @Test
    void parseSelectableYear_null_returnsNull() {
        assertNull(historyService.parseSelectableYear(null));
    }

    private static TournamentHistoryDetailDto detailDto(String startAt, int timeLimit) {
        TournamentHistoryDetailDto dto = new TournamentHistoryDetailDto();
        dto.setId(7);
        dto.setName("春の大会");
        dto.setStartAt(OffsetDateTime.parse(startAt));
        dto.setTimeLimit(timeLimit);
        dto.setParticipantCount(38);
        dto.setResultPublished(false);
        return dto;
    }

    private static RankingDto ranking(int rank, String userName, String score) {
        RankingDto dto = new RankingDto();
        dto.setRank(rank);
        dto.setUserName(userName);
        dto.setScore(new BigDecimal(score));
        return dto;
    }

    private static TournamentQuestionDto question(int order, String name, String difficultyName) {
        TournamentQuestionDto dto = new TournamentQuestionDto();
        dto.setQuestionOrder(order);
        dto.setName(name);
        dto.setDifficultyName(difficultyName);
        return dto;
    }

    @Test
    void 詳細を画面の形に詰め替える() {
        // UTC の 04:00 は日本時間の 13:00
        when(tournamentRepository.findHistoryDetail("spring")).thenReturn(detailDto("2024-07-21T04:00Z", 150));
        when(tournamentRepository.findTopRankings(7)).thenReturn(List.of(
                ranking(1, "太郎", "1400.0"), ranking(1, "花子", "1400.0"), ranking(3, "次郎", "990.5"), ranking(4, "三郎", "0.0")));
        when(tournamentRepository.findTournamentQuestions(7)).thenReturn(List.of(
                question(1, "FizzBuzz", "初級"), question(2, "素数判定", "中級"),
                question(5, "迷路", "上級"), question(6, "難問", "超級"), question(9, "謎", "特級")));

        TournamentHistoryDetailViewModel detail = historyService.getDetail("spring");

        assertEquals(7, detail.getId());
        assertEquals("春の大会", detail.getName());
        assertEquals("2024/07/21(日) 13:00～15:30", detail.getDateText());
        assertEquals(38, detail.getParticipantCount());
        assertFalse(detail.isResultPublished());

        List<RankingViewModel> rankings = detail.getRankings();
        assertEquals(List.of(1, 1, 3, 4), rankings.stream().map(RankingViewModel::getRank).toList());
        assertEquals(List.of("1,400", "1,400", "990.5", "0"), rankings.stream().map(RankingViewModel::getScoreText).toList());
        assertEquals(List.of("rank-first", "rank-first", "rank-third", ""),
                rankings.stream().map(RankingViewModel::getItemClass).toList());
        assertEquals(List.of("first", "first", "third", ""),
                rankings.stream().map(RankingViewModel::getNumberClass).toList());
        assertEquals(List.of(true, true, false, false), rankings.stream().map(RankingViewModel::isCrown).toList());

        List<TournamentQuestionViewModel> questions = detail.getQuestions();
        assertEquals(List.of(1, 2, 3, 4, 5), questions.stream().map(TournamentQuestionViewModel::getNumber).toList());
        assertEquals("FizzBuzz", questions.get(0).getName());
        assertEquals("初級", questions.get(0).getDifficultyName());
        assertEquals(List.of("beginner", "intermediate", "advanced", "expert", ""),
                questions.stream().map(TournamentQuestionViewModel::getDifficultyClass).toList());
    }

    private static TournamentQuestionDto question(int id, boolean approved, boolean deleted) {
        TournamentQuestionDto dto = question(id, "問題" + id, "初級");
        dto.setId(id);
        dto.setApproved(approved);
        dto.setDeleted(deleted);
        return dto;
    }

    @Test
    void 承認済みで削除されていない問題だけリンクにする() {
        when(tournamentRepository.findHistoryDetail("spring")).thenReturn(detailDto("2024-07-21T04:00Z", 60));
        when(tournamentRepository.findTopRankings(7)).thenReturn(List.of());
        when(tournamentRepository.findTournamentQuestions(7)).thenReturn(List.of(
                question(11, true, false), question(12, false, false), question(13, true, true)));

        List<TournamentQuestionViewModel> questions = historyService.getDetail("spring").getQuestions();

        assertEquals(List.of(11, 12, 13), questions.stream().map(TournamentQuestionViewModel::getId).toList());
        assertEquals(List.of(true, false, false), questions.stream().map(TournamentQuestionViewModel::isLinkable).toList());
    }

    @Test
    void 二位のクラスを付ける() {
        when(tournamentRepository.findHistoryDetail("spring")).thenReturn(detailDto("2024-07-21T04:00Z", 60));
        when(tournamentRepository.findTopRankings(7)).thenReturn(List.of(ranking(1, "太郎", "10"), ranking(2, "花子", "5")));
        when(tournamentRepository.findTournamentQuestions(7)).thenReturn(List.of());

        RankingViewModel second = historyService.getDetail("spring").getRankings().get(1);

        assertEquals("rank-second", second.getItemClass());
        assertEquals("second", second.getNumberClass());
    }

    @Test
    void 日をまたぐ大会は終わりにも日付を付ける() {
        // 日本時間の 2024/07/21 23:00 から 180 分
        when(tournamentRepository.findHistoryDetail("night")).thenReturn(detailDto("2024-07-21T23:00+09:00", 180));
        when(tournamentRepository.findTopRankings(7)).thenReturn(List.of());
        when(tournamentRepository.findTournamentQuestions(7)).thenReturn(List.of());

        TournamentHistoryDetailViewModel detail = historyService.getDetail("night");

        assertEquals("2024/07/21(日) 23:00～2024/07/22(月) 02:00", detail.getDateText());
        assertTrue(detail.getRankings().isEmpty());
    }

    @Test
    void 大会がなければ例外を投げる() {
        when(tournamentRepository.findHistoryDetail("none")).thenReturn(null);

        TournamentHistoryNotFoundException e =
                assertThrows(TournamentHistoryNotFoundException.class, () -> historyService.getDetail("none"));
        assertEquals("大会が見つかりません。", e.getMessage());
    }
}
