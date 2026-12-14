package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.TournamentHistoryDto;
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

    @Delete("DELETE FROM question_list WHERE tournament_id = #{tournamentId}")
    void deleteQuestionList(int tournamentId);

    // 利用者側の詳細画面用。非公開・削除済み大会は返さない。
    @Select("SELECT * FROM tournaments WHERE url = #{url} AND is_published = true AND is_deleted = false")
    Tournament selectPublishedTournamentByUrl(@Param("url") String url);

    @Select("SELECT name FROM languages ORDER BY name")
    List<String> selectAllLanguageNames();
}
