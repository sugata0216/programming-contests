package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import com.example.programmingcontests.mapper.TournamentNoticeTokenMapper;
import org.springframework.stereotype.Repository;

@Repository
public class TournamentNoticeTokenRepository {
    private final TournamentNoticeTokenMapper tournamentNoticeTokenMapper;

    public TournamentNoticeTokenRepository(TournamentNoticeTokenMapper tournamentNoticeTokenMapper) {
        this.tournamentNoticeTokenMapper = tournamentNoticeTokenMapper;
    }

    public void insertToken(TournamentNoticeToken token) {
        tournamentNoticeTokenMapper.insertToken(token);
    }

    public VerificationTargetDto getVerificationTarget(String tokenHash) {
        return tournamentNoticeTokenMapper.getVerificationTarget(tokenHash);
    }
}
