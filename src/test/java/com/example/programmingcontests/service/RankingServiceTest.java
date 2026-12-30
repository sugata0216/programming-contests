package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.ScoreboardNotAvailableException;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentResultNotPublishableException;
import com.example.programmingcontests.repository.RankingRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.RankingViewModel;
import com.example.programmingcontests.viewmodel.ScoreboardViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RankingServiceTest {
    private RankingRepository rankingRepository;
    private TournamentRepository tournamentRepository;
    private RankingService rankingService;

    @BeforeEach
    void setUp() {
        rankingRepository = mock(RankingRepository.class);
        tournamentRepository = mock(TournamentRepository.class);
        rankingService = new RankingService(rankingRepository, tournamentRepository);
    }

    private void givenTournament10(boolean isPublished, String status) {
        Tournament tournament = new Tournament();
        tournament.setId(10);
        tournament.setUrl("spring");
        tournament.setIsPublished(isPublished);
        tournament.setStatus(status);
        when(tournamentRepository.selectTournamentByIdForUpdate(10)).thenReturn(tournament);
    }

    private void assertNotPublishable(String message) {
        TournamentResultNotPublishableException e = assertThrows(TournamentResultNotPublishableException.class,
                () -> rankingService.publishResult(10));
        assertEquals(message, e.getMessage());
        assertEquals("spring", e.getTournamentUrl());
    }

    @Test
    void 順位表を計算し直す() {
        rankingService.updateRankings();

        verify(rankingRepository).updateRankings();
    }

    @Test
    void 採点が済んでいるか確かめてから計算し直して公開する() {
        givenTournament10(true, "after");
        when(rankingRepository.publishRankings(10)).thenReturn(2);

        assertEquals("spring", rankingService.publishResult(10));

        InOrder order = inOrder(tournamentRepository, rankingRepository);
        order.verify(tournamentRepository).selectTournamentByIdForUpdate(10);
        order.verify(rankingRepository).existsUnscoredAnswer(10);
        order.verify(rankingRepository).updateRankings();
        order.verify(rankingRepository).publishRankings(10);
    }

    @Test
    void 大会がなければ公開できない() {
        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> rankingService.publishResult(10));
        assertEquals("大会が見つかりません", e.getMessage());
    }

    @Test
    void 終了していない大会と未公開の大会の結果は公開できない() {
        givenTournament10(true, "before");
        assertNotPublishable("結果を公開できるのは終了した大会だけです");
        givenTournament10(true, "ongoing");
        assertNotPublishable("結果を公開できるのは終了した大会だけです");
        givenTournament10(false, "after");
        assertNotPublishable("結果を公開できるのは終了した大会だけです");

        verify(rankingRepository, never()).publishRankings(anyInt());
    }

    @Test
    void 公開済みの結果はもう一度公開できない() {
        givenTournament10(true, "after");
        when(rankingRepository.existsPublishedRanking(10)).thenReturn(true);

        assertNotPublishable("結果はすでに公開されています");
        verify(rankingRepository, never()).publishRankings(anyInt());
    }

    @Test
    void 採点が終わっていない解答があれば公開できない() {
        givenTournament10(true, "after");
        when(rankingRepository.existsUnscoredAnswer(10)).thenReturn(true);

        assertNotPublishable("採点が終わっていない解答があります。採点が終わってから公開してください");
        verify(rankingRepository, never()).publishRankings(anyInt());
    }

    @Test
    void エントリーした利用者がいなければ公開できない() {
        givenTournament10(true, "after");
        when(rankingRepository.publishRankings(10)).thenReturn(0);

        assertNotPublishable("エントリーした利用者がいない大会の結果は公開できません");
    }

    private static final OffsetDateTime START = OffsetDateTime.parse("2026-12-29T10:00+09:00");

    // 60分の大会。終了は 11:00
    private Tournament givenScoreboardTournament(String status, Integer stopRemainingTime) {
        Tournament tournament = new Tournament();
        tournament.setId(10);
        tournament.setName("春の大会");
        tournament.setDate(START);
        tournament.setTimeLimit(60);
        tournament.setStopRemainingTime(stopRemainingTime);
        tournament.setStatus(status);
        when(tournamentRepository.selectTournamentById(10)).thenReturn(tournament);
        when(tournamentRepository.findTopRankings(10)).thenReturn(List.of(ranking(1, "今の1位", "1400.0")));
        when(rankingRepository.selectFrozenRankings(10)).thenReturn(List.of(
                ranking(1, "停止時点の1位", "300.5"), ranking(10, "10位A", "10"), ranking(10, "10位B", "10"),
                ranking(12, "12位", "0")));
        return tournament;
    }

    private static RankingDto ranking(int rank, String userName, String score) {
        RankingDto dto = new RankingDto();
        dto.setRank(rank);
        dto.setUserName(userName);
        dto.setScore(new BigDecimal(score));
        return dto;
    }

    private static List<String> names(ScoreboardViewModel scoreboard) {
        return scoreboard.getRankings().stream().map(RankingViewModel::getUserName).toList();
    }

    @Test
    void 開催中は今の順位と残り時間を返す() {
        givenScoreboardTournament("ongoing", null);

        ScoreboardViewModel scoreboard = rankingService.getScoreboard(10, START.plusMinutes(10).plusSeconds(1));

        assertEquals(10, scoreboard.getTournamentId());
        assertEquals("春の大会", scoreboard.getTournamentName());
        assertEquals(49 * 60 + 59, scoreboard.getRemainingSeconds());
        assertTrue(scoreboard.isAutoUpdating());
        assertFalse(scoreboard.isResultPublished());
        assertEquals("自動更新中", scoreboard.getStatusLabel());
        assertEquals("提出があるたびに順位が更新されます。", scoreboard.getStatusText());
        assertEquals(List.of("今の1位"), names(scoreboard));
        assertEquals("1,400", scoreboard.getRankings().get(0).getScoreText());
    }

    @Test
    void 更新停止の時刻になると停止時点の10位以内を返す() {
        givenScoreboardTournament("ongoing", 10);

        ScoreboardViewModel before = rankingService.getScoreboard(10, START.plusMinutes(50).minusNanos(1));
        assertTrue(before.isAutoUpdating());
        assertEquals(List.of("今の1位"), names(before));

        ScoreboardViewModel stopped = rankingService.getScoreboard(10, START.plusMinutes(50));
        assertFalse(stopped.isAutoUpdating());
        assertEquals("自動更新停止中", stopped.getStatusLabel());
        assertEquals("停止時点の順位を表示しています。最終順位は大会終了後のお楽しみです。", stopped.getStatusText());
        assertEquals(List.of("停止時点の1位", "10位A", "10位B"), names(stopped));
        assertEquals(600, stopped.getRemainingSeconds());
    }

    @Test
    void 終了時刻を過ぎても残り時間は負にならない() {
        givenScoreboardTournament("ongoing", null);

        assertEquals(0, rankingService.getScoreboard(10, START.plusMinutes(61)).getRemainingSeconds());
    }

    @Test
    void 終了して未公開なら更新停止の設定に合わせて順位を選ぶ() {
        givenScoreboardTournament("after", 10);
        ScoreboardViewModel frozen = rankingService.getScoreboard(10, START.plusMinutes(70));
        assertFalse(frozen.isAutoUpdating());
        assertFalse(frozen.isResultPublished());
        assertEquals("大会終了", frozen.getStatusLabel());
        assertEquals("最終結果は、大会運営の確認後に公開されます。", frozen.getStatusText());
        assertEquals(List.of("停止時点の1位", "10位A", "10位B"), names(frozen));

        givenScoreboardTournament("after", null);
        assertEquals(List.of("今の1位"), names(rankingService.getScoreboard(10, START.plusMinutes(70))));
    }

    // DB とアプリの時計がずれていると、終了になった大会でも、アプリの時刻では終了時刻より前のことがある
    @Test
    void 終了になっていれば時刻によらず停止時点の順位と残り0秒を返す() {
        givenScoreboardTournament("after", 10);

        ScoreboardViewModel scoreboard = rankingService.getScoreboard(10, START.plusMinutes(40));

        assertEquals(0, scoreboard.getRemainingSeconds());
        assertEquals("大会終了", scoreboard.getStatusLabel());
        assertEquals(List.of("停止時点の1位", "10位A", "10位B"), names(scoreboard));
    }

    @Test
    void 結果を公開したら更新停止を設定した大会でも最終結果を返す() {
        givenScoreboardTournament("after", 10);
        when(rankingRepository.existsPublishedRanking(10)).thenReturn(true);

        ScoreboardViewModel scoreboard = rankingService.getScoreboard(10, START.plusMinutes(70));

        assertFalse(scoreboard.isAutoUpdating());
        assertTrue(scoreboard.isResultPublished());
        assertEquals("最終結果", scoreboard.getStatusLabel());
        assertEquals("大会運営が公開した最終結果を表示しています。", scoreboard.getStatusText());
        assertEquals(List.of("今の1位"), names(scoreboard));
    }

    @Test
    void 大会がないか始まっていなければスコアボードは開けない() {
        ScoreboardNotAvailableException notFound = assertThrows(ScoreboardNotAvailableException.class,
                () -> rankingService.getScoreboard(10));
        assertEquals("大会が見つかりません", notFound.getMessage());

        givenScoreboardTournament("before", null);
        ScoreboardNotAvailableException notStarted = assertThrows(ScoreboardNotAvailableException.class,
                () -> rankingService.getScoreboard(10));
        assertEquals("スコアボードは大会の開始後に開けます", notStarted.getMessage());
    }
}
