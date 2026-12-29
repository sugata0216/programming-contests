package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.dto.TournamentHistoryDetailDto;
import com.example.programmingcontests.dto.TournamentHistoryDto;
import com.example.programmingcontests.dto.TournamentQuestionDto;
import com.example.programmingcontests.dto.TournamentListDto;
import com.example.programmingcontests.entity.Tournament;
import java.time.OffsetDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface TournamentMapper {

    /**
     * 大会履歴一覧(利用者側)用。終了した大会を、開催開始が新しい順に返す。
     * 結果が未公開の大会も含める(画面側でグレーアウトする)。
     * result_published は、その大会のランキングに「公開済み」の行があるかどうか。
     * keyword は null にせず、絞り込まない場合は "" を渡す(部分一致)。
     * start_at・result_published は、設定 map-underscore-to-camel-case=true で
     * startAt・resultPublished に入る。
     */
    @Select("""
            SELECT t.name,
                   t.url,
                   t.date AS start_at,
                   EXISTS (SELECT 1 FROM rankings r
                           WHERE r.tournament_id = t.id
                             AND r.is_published = true) AS result_published
            FROM tournaments t
            WHERE t.is_published = true
              AND t.is_deleted = false
              AND t.status = 'after'
              AND t.date >= #{from}
              AND t.date < #{to}
              AND t.name LIKE CONCAT('%', #{keyword}, '%')
            ORDER BY t.date DESC
            """)
    List<TournamentHistoryDto> selectHistory(@Param("from") OffsetDateTime from,
                                             @Param("to") OffsetDateTime to,
                                             @Param("keyword") String keyword);

    /**
     * 大会履歴詳細(運営側)用。一覧(selectHistory)と同じ条件の大会だけを返し、なければ null。
     * participant_count は entry_users の件数、result_published は一覧と同じ決め方。
     */
    @Select("""
            SELECT t.id,
                   t.name,
                   t.date AS start_at,
                   t.time_limit,
                   (SELECT count(*) FROM entry_users e WHERE e.tournament_id = t.id) AS participant_count,
                   EXISTS (SELECT 1 FROM rankings r
                           WHERE r.tournament_id = t.id
                             AND r.is_published = true) AS result_published
            FROM tournaments t
            WHERE t.url = #{url}
              AND t.is_published = true
              AND t.is_deleted = false
              AND t.status = 'after'
            """)
    TournamentHistoryDetailDto selectHistoryDetail(String url);

    /**
     * 大会の順位のうち、10位以内の行をすべて返す(10位が同点なら11行以上になる)。
     * 同点は同じ順位にし、次の順位は飛ばす(RANK)。同点の中はユーザー名の順。
     * 運営が公開前に確かめる画面で使うので、rankings.is_published では絞らない。
     */
    @Select("""
            SELECT ranked.rank, ranked.user_name, ranked.score
            FROM (SELECT RANK() OVER (ORDER BY r.score DESC) AS rank,
                         u.name AS user_name,
                         r.score,
                         r.user_id
                  FROM rankings r
                  JOIN users u ON u.id = r.user_id
                  WHERE r.tournament_id = #{tournamentId}) ranked
            WHERE ranked.rank <= 10
            ORDER BY ranked.rank, ranked.user_name, ranked.user_id
            """)
    List<RankingDto> selectTopRankings(int tournamentId);

    /** 大会で出題した問題を、出題順に難易度の名前付きで返す。出題したあとで削除された問題も含める */
    @Select("""
            SELECT ql.question_order, q.id, q.name, q.statement, d.name AS difficulty_name,
                   q.is_approved AS approved, q.is_deleted AS deleted
            FROM question_list ql
            JOIN questions q ON q.id = ql.question_id
            JOIN difficulty d ON d.id = q.difficulty
            WHERE ql.tournament_id = #{tournamentId}
            ORDER BY ql.question_order
            """)
    List<TournamentQuestionDto> selectTournamentQuestions(int tournamentId);

    /**
     * TOPページ(大会一覧)用。公開済みで、開催予定(before)か開催中(ongoing)の大会を返す。
     * 並び順は、開催中が先、そのあとは開催開始が早い順。
     * entered は、userId のユーザーが、その大会の出場ユーザ(entry_users)に入っているか。
     * userId が null(未ログインなど)のときは、すべて false になる。
     */
    @Select("""
            SELECT t.name,
                   t.url,
                   t.date AS start_at,
                   t.status,
                   EXISTS (SELECT 1 FROM entry_users e
                           WHERE e.tournament_id = t.id
                             AND e.user_id = #{userId, jdbcType=INTEGER}) AS entered
            FROM tournaments t
            WHERE t.is_published = true
              AND t.is_deleted = false
              AND t.status IN ('before', 'ongoing')
            ORDER BY CASE t.status WHEN 'ongoing' THEN 0 ELSE 1 END,
                     t.date ASC
            """)
    List<TournamentListDto> selectActive(@Param("userId") Integer userId);
            
    // 採番された id は tournament.id に入る。status、is_published、is_deleted、created_at は DB の既定値になる
    @Insert("INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, url)"
            + " VALUES (#{name}, #{date}, #{description}, #{timeLimit}, #{stopRemainingTime}, #{url})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insertTournament(Tournament tournament);

    // 論理削除済みの大会も数える
    @Select("SELECT EXISTS (SELECT 1 FROM tournaments WHERE url = #{url})")
    boolean existsTournamentByUrl(String url);

    @Insert("INSERT INTO question_list (tournament_id, question_id, question_order)"
            + " VALUES (#{tournamentId}, #{questionId}, #{questionOrder})")
    void insertQuestionList(@Param("tournamentId") int tournamentId,
                            @Param("questionId") int questionId,
                            @Param("questionOrder") int questionOrder);

    // 大会一覧(大会運営・管理者側)用。削除済みを除く全大会を、開始日時が新しい順に返す
    @Select("SELECT * FROM tournaments WHERE is_deleted = false ORDER BY date DESC, id DESC")
    List<Tournament> selectAllForAdmin();

    // 削除済みなら null
    @Select("SELECT * FROM tournaments WHERE id = #{id} AND is_deleted = false")
    Tournament selectTournamentById(int id);

    // 出題する問題の id を出題順に返す
    @Select("SELECT question_id FROM question_list WHERE tournament_id = #{tournamentId} ORDER BY question_order")
    List<Integer> selectQuestionIdsByTournamentId(int tournamentId);

    // 下書き(未公開かつ開催前で、削除されていない)のときだけ更新する。更新した件数を返す
    @Update("UPDATE tournaments SET name = #{name}, date = #{date}, description = #{description},"
            + " time_limit = #{timeLimit}, stop_remaining_time = #{stopRemainingTime}, url = #{url},"
            + " updated_at = current_timestamp"
            + " WHERE id = #{id} AND is_deleted = false AND is_published = false AND status = 'before'")
    int updateDraftTournament(Tournament tournament);

    // 公開の確認から更新までのあいだ、大会の行をロックする。削除済みなら null
    @Select("SELECT * FROM tournaments WHERE id = #{id} AND is_deleted = false FOR UPDATE")
    Tournament selectTournamentByIdForUpdate(int id);

    // 出題する問題に、承認されていないか削除された問題があるか
    @Select("SELECT EXISTS (SELECT 1 FROM question_list ql JOIN questions q ON q.id = ql.question_id"
            + " WHERE ql.tournament_id = #{tournamentId} AND (q.is_approved = false OR q.is_deleted = true))")
    boolean existsUnusableQuestion(int tournamentId);

    // 下書き(未公開かつ開催前で、削除されていない)のときだけ公開する。更新した件数を返す
    @Update("UPDATE tournaments SET is_published = true, updated_at = current_timestamp"
            + " WHERE id = #{id} AND is_deleted = false AND is_published = false AND status = 'before'")
    int publishDraftTournament(int id);

    // 公開済みで開催前(削除されていない)のときだけ開催中にし、開始日時を開始した時刻に書き換える。更新した件数を返す
    @Update("UPDATE tournaments SET status = 'ongoing', date = current_timestamp, updated_at = current_timestamp"
            + " WHERE id = #{id} AND is_deleted = false AND is_published = true AND status = 'before'")
    int startPublishedTournament(int id);

    // 開始(date)から制限時間がたった開催中の大会を、まとめて終了にする。更新した件数を返す
    @Update("UPDATE tournaments SET status = 'after', updated_at = current_timestamp"
            + " WHERE status = 'ongoing' AND is_deleted = false"
            + " AND date + make_interval(mins => time_limit) <= current_timestamp")
    int finishExpiredTournaments();

    @Delete("DELETE FROM question_list WHERE tournament_id = #{tournamentId}")
    void deleteQuestionList(int tournamentId);

    // 利用者側の詳細画面用。非公開・削除済み大会は返さない。
    @Select("SELECT * FROM tournaments WHERE url = #{url} AND is_published = true AND is_deleted = false")
    Tournament selectPublishedTournamentByUrl(@Param("url") String url);

    @Select("SELECT name FROM languages ORDER BY name")
    List<String> selectAllLanguageNames();

    /**
     * 大会での、指定した利用者自身の順位。順位の付け方は selectTopRankings と同じ(RANK)。
     * 順位の行がない(エントリーしていない、または順位が未作成)なら null。
     */
    @Select("""
        SELECT ranked.rank, ranked.user_name, ranked.score
        FROM (SELECT RANK() OVER (ORDER BY r.score DESC) AS rank,
                     u.name AS user_name,
                     r.score,
                     r.user_id
              FROM rankings r
              JOIN users u ON u.id = r.user_id
              WHERE r.tournament_id = #{tournamentId}) ranked
        WHERE ranked.user_id = #{userId}
        """)
    RankingDto selectRanking(@Param("tournamentId") int tournamentId,
                             @Param("userId") int userId);
}
