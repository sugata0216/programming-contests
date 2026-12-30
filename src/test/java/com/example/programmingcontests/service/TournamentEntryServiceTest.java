package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.repository.RankingRepository;
import com.example.programmingcontests.repository.TournamentEntryRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.TournamentDetailViewModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TournamentEntryServiceTest {
    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentEntryRepository tournamentEntryRepository;

    @Mock
    private RankingRepository rankingRepository;

    @InjectMocks
    private TournamentEntryService tournamentEntryService;

    private TournamentDetailViewModel getDetail(String status, String date, int timeLimit) {
        Tournament tournament = new Tournament();
        tournament.setId(7);
        tournament.setName("春の大会");
        tournament.setUrl("spring");
        tournament.setStatus(status);
        tournament.setDate(OffsetDateTime.parse(date));
        tournament.setTimeLimit(timeLimit);
        when(tournamentRepository.selectPublishedTournamentByUrl("spring")).thenReturn(tournament);
        when(tournamentRepository.selectAllLanguageNames()).thenReturn(List.of("Java", "Python"));
        return tournamentEntryService.getTournamentDetail("spring", 3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"before", "ongoing"})
    void 終了していない大会では公開済みかを調べない(String status) {
        TournamentDetailViewModel detail = getDetail(status, "2099-04-01T01:00Z", 60);

        assertFalse(detail.isFinished());
        assertFalse(detail.isResultPublished());
        verify(rankingRepository, never()).existsPublishedRanking(anyInt());
    }

    @Test
    void 終了して結果が未公開の大会() {
        when(rankingRepository.existsPublishedRanking(7)).thenReturn(false);

        TournamentDetailViewModel detail = getDetail("after", "2024-07-21T01:00Z", 60);

        assertTrue(detail.isFinished());
        assertFalse(detail.isResultPublished());
    }

    @Test
    void 終了して結果が公開済みの大会() {
        when(rankingRepository.existsPublishedRanking(7)).thenReturn(true);

        TournamentDetailViewModel detail = getDetail("after", "2024-07-21T01:00Z", 60);

        assertTrue(detail.isFinished());
        assertTrue(detail.isResultPublished());
    }

    @Test
    void 日時を日本時間で出す() {
        // UTC の 14:30 は日本時間の 23:30。60分後は翌日になる
        TournamentDetailViewModel detail = getDetail("before", "2099-04-01T14:30Z", 60);

        assertEquals("2099年4月1日(水) 23:30～2099年4月2日(木) 00:30", detail.getDateText());
    }
}
