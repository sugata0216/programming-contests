package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.TournamentHistoryDto;
import com.example.programmingcontests.dto.TournamentListDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.mapper.TournamentMapper;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Repository;

/** Service からDBアクセスを隠す窓口(中身は Mapper を呼ぶだけ) */
@Repository
public class TournamentRepository {

    private final TournamentMapper tournamentMapper;

    public TournamentRepository(TournamentMapper tournamentMapper) {
        this.tournamentMapper = tournamentMapper;
    }

    public List<TournamentHistoryDto> findHistory(OffsetDateTime from, OffsetDateTime to, String keyword) {
        return tournamentMapper.selectHistory(from, to, keyword);
    }

    /** 開催予定・開催中の大会。userId は、出場登録済みかの判定に使う(null 可) */
    public List<TournamentListDto> findActive(Integer userId) {
        return tournamentMapper.selectActive(userId);
    }
      
    public void insertTournament(Tournament tournament) {
        tournamentMapper.insertTournament(tournament);
    }

    public boolean existsTournamentByUrl(String url) {
        return tournamentMapper.existsTournamentByUrl(url);
      
    }

    public void insertQuestionList(int tournamentId, int questionId, int questionOrder) {
        tournamentMapper.insertQuestionList(tournamentId, questionId, questionOrder);
    }
}
