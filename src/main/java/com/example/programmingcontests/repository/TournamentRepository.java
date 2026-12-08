package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.mapper.TournamentMapper;
import org.springframework.stereotype.Repository;

@Repository
public class TournamentRepository {
    private final TournamentMapper tournamentMapper;

    public TournamentRepository(TournamentMapper tournamentMapper) {
        this.tournamentMapper = tournamentMapper;
    }

    public void insertTournament(Tournament tournament) {
        tournamentMapper.insertTournament(tournament);
    }

    public boolean existsTournamentByUrl(String url) {
        return tournamentMapper.existsTournamentByUrl(url);
    }
}
