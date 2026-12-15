package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.TournamentProblemDto;
import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.mapper.TournamentProblemMapper;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class TournamentProblemRepository {
    private final TournamentProblemMapper tournamentProblemMapper;

    public TournamentProblemRepository(TournamentProblemMapper tournamentProblemMapper) {
        this.tournamentProblemMapper = tournamentProblemMapper;
    }

    public List<TournamentProblemDto> selectProblems(int tournamentId, int userId) {
        return tournamentProblemMapper.selectProblems(tournamentId, userId);
    }

    public List<Difficulty> selectAllDifficulties() {
        return tournamentProblemMapper.selectAllDifficulties();
    }
}