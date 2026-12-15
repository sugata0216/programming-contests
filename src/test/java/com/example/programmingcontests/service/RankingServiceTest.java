package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentResultNotPublishableException;
import com.example.programmingcontests.repository.RankingRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
}
