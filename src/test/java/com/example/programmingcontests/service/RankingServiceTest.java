package com.example.programmingcontests.service;

import com.example.programmingcontests.repository.RankingRepository;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RankingServiceTest {
    @Test
    void 順位表を計算し直す() {
        RankingRepository rankingRepository = mock(RankingRepository.class);

        new RankingService(rankingRepository).updateRankings();

        verify(rankingRepository).updateRankings();
    }
}
