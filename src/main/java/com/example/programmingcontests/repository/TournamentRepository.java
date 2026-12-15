package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.dto.TournamentHistoryDetailDto;
import com.example.programmingcontests.dto.TournamentHistoryDto;
import com.example.programmingcontests.dto.TournamentQuestionDto;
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

    public TournamentHistoryDetailDto findHistoryDetail(String url) {
        return tournamentMapper.selectHistoryDetail(url);
    }

    public List<RankingDto> findTopRankings(int tournamentId) {
        return tournamentMapper.selectTopRankings(tournamentId);
    }

    public List<TournamentQuestionDto> findTournamentQuestions(int tournamentId) {
        return tournamentMapper.selectTournamentQuestions(tournamentId);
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

    /** 大会一覧(大会運営・管理者側)。削除済みを除く全大会を、開始日時が新しい順に */
    public List<Tournament> selectAllForAdmin() {
        return tournamentMapper.selectAllForAdmin();
    }

    /** 削除済みなら null */
    public Tournament selectTournamentById(int id) {
        return tournamentMapper.selectTournamentById(id);
    }

    public List<Integer> selectQuestionIdsByTournamentId(int tournamentId) {
        return tournamentMapper.selectQuestionIdsByTournamentId(tournamentId);
    }

    /** 下書きのときだけ更新し、更新した件数を返す */
    public int updateDraftTournament(Tournament tournament) {
        return tournamentMapper.updateDraftTournament(tournament);
    }

    /** 大会の行をロックして読む。削除済みなら null */
    public Tournament selectTournamentByIdForUpdate(int id) {
        return tournamentMapper.selectTournamentByIdForUpdate(id);
    }

    public boolean existsUnusableQuestion(int tournamentId) {
        return tournamentMapper.existsUnusableQuestion(tournamentId);
    }

    /** 下書きのときだけ公開し、更新した件数を返す */
    public int publishDraftTournament(int id) {
        return tournamentMapper.publishDraftTournament(id);
    }

    /** 公開済みで開催前のときだけ開始し、更新した件数を返す */
    public int startPublishedTournament(int id) {
        return tournamentMapper.startPublishedTournament(id);
    }

    /** 制限時間を過ぎた開催中の大会を終了にし、更新した件数を返す */
    public int finishExpiredTournaments() {
        return tournamentMapper.finishExpiredTournaments();
    }

    public void deleteQuestionList(int tournamentId) {
        tournamentMapper.deleteQuestionList(tournamentId);
    }

    public Tournament selectPublishedTournamentByUrl(String url) {
        return tournamentMapper.selectPublishedTournamentByUrl(url);
    }

    public List<String> selectAllLanguageNames() {
        return tournamentMapper.selectAllLanguageNames();
    }

    /** 大会での、指定した利用者自身の順位。順位の行がなければ null */
    public RankingDto findRanking(int tournamentId, int userId) {
        return tournamentMapper.selectRanking(tournamentId, userId);
    }
}
