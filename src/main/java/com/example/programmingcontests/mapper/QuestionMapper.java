package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.QuestionListItemDto;
import com.example.programmingcontests.dto.QuestionTournamentDto;
import com.example.programmingcontests.entity.Question;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

// 問題一覧の3つのタブ。どの問題も、どれか1つのタブにだけ入る
//   承認済み: is_approved = true
//   仮保存: is_draft = true かつ is_approved = false
//   リクエスト済み: is_draft = false かつ is_approved = false（確認待ち・拒否・保留）
@Mapper
public interface QuestionMapper {
    // 大会の出題の選択肢と確認用。問題文と説明は使わないので取得しない
    @Select("SELECT id, name, difficulty, notes, is_draft, is_approved, created_at, created_user_id, updated_at, updated_user_id, is_deleted"
            + " FROM questions WHERE is_approved = true AND is_deleted = false ORDER BY id")
    List<Question> getApprovedQuestions();

    // 問題一覧の「承認済み」。keyword は問題名の一部で、空文字なら絞り込まない（% なども文字のまま探す）。
    // difficulty は null なら絞り込まない
    @Select("SELECT q.id, q.name, q.management_name, u.name AS created_user_name, d.name AS difficulty_name,"
            + " CASE WHEN char_length(q.statement) > 60 THEN left(q.statement, 60) || '…' ELSE q.statement END AS statement_summary,"
            + " q.created_user_id, EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id"
            + " WHERE ql.question_id = q.id AND t.status IN ('ongoing', 'after')) AS in_started_tournament,"
            + " EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id"
            + " WHERE ql.question_id = q.id AND t.status IN ('before', 'ongoing') AND t.is_deleted = false) AS in_upcoming_tournament"
            + " FROM questions q JOIN difficulty d ON d.id = q.difficulty JOIN users u ON u.id = q.created_user_id"
            + " WHERE q.is_approved = true AND q.is_deleted = false"
            + " AND strpos(lower(q.name), lower(#{keyword})) > 0"
            + " AND (CAST(#{difficulty} AS integer) IS NULL OR q.difficulty = CAST(#{difficulty} AS integer))"
            + " ORDER BY q.id")
    List<QuestionListItemDto> getApprovedListItems(@Param("keyword") String keyword, @Param("difficulty") Integer difficulty);

    // 問題と、その問題を使う大会(削除済みを除く)の組。大会の開催日時の新しい順
    @Select("SELECT ql.question_id, t.id AS tournament_id, t.name AS tournament_name, t.status, t.is_published AS published"
            + " FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id"
            + " WHERE t.is_deleted = false ORDER BY t.date DESC, t.id DESC")
    List<QuestionTournamentDto> getQuestionTournaments();

    // 問題一覧の「仮保存」。createdUserId が null なら全員分
    @Select("SELECT q.id, q.name, q.management_name, u.name AS created_user_name, d.name AS difficulty_name,"
            + " q.created_user_id, EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id"
            + " WHERE ql.question_id = q.id AND t.status IN ('ongoing', 'after')) AS in_started_tournament"
            + " FROM questions q JOIN difficulty d ON d.id = q.difficulty JOIN users u ON u.id = q.created_user_id"
            + " WHERE q.is_draft = true AND q.is_approved = false AND q.is_deleted = false"
            + " AND (CAST(#{createdUserId} AS integer) IS NULL OR q.created_user_id = CAST(#{createdUserId} AS integer))"
            + " ORDER BY q.id")
    List<QuestionListItemDto> getDraftListItems(@Param("createdUserId") Integer createdUserId);

    // 問題一覧の「リクエスト済み」。最新のリクエスト（履歴と同じ並び）とその判断も取る。createdUserId が null なら全員分。
    // 並びは、結果が未送信のリクエスト（古い順）、送信済み、リクエストの記録なしの順
    @Select("SELECT q.id, q.name, q.management_name, u.name AS created_user_name, d.name AS difficulty_name, latest.question_status, latest.review_reason, latest.reviewed_at,"
            + " latest.request_id, latest.created_at AS requested_at, latest.description AS request_description"
            + " FROM questions q JOIN difficulty d ON d.id = q.difficulty JOIN users u ON u.id = q.created_user_id"
            + " LEFT JOIN LATERAL (SELECT rq.question_status, rq.review_reason, r.reviewed_at, r.id AS request_id, r.created_at, r.description"
            + " FROM request_questions rq JOIN requests r ON r.id = rq.request_id"
            + " WHERE rq.question_id = q.id ORDER BY r.created_at DESC, r.id DESC LIMIT 1) latest ON true"
            + " WHERE q.is_draft = false AND q.is_approved = false AND q.is_deleted = false"
            + " AND (CAST(#{createdUserId} AS integer) IS NULL OR q.created_user_id = CAST(#{createdUserId} AS integer))"
            + " ORDER BY CASE WHEN latest.request_id IS NULL THEN 2 WHEN latest.reviewed_at IS NULL THEN 0 ELSE 1 END,"
            + " CASE WHEN latest.reviewed_at IS NULL THEN latest.created_at END,"
            + " CASE WHEN latest.reviewed_at IS NULL THEN latest.request_id END, q.id")
    List<QuestionListItemDto> getRequestedListItems(@Param("createdUserId") Integer createdUserId);

    // 採番された id は question.id に入る
    @Insert("INSERT INTO questions (name, management_name, difficulty, notes, statement, explanation_input, explanation_output, created_user_id)"
            + " VALUES (#{name}, #{managementName}, #{difficulty}, #{notes}, #{statement}, #{explanationInput}, #{explanationOutput}, #{createdUserId})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insertQuestion(Question question);

    // 論理削除済みの問題も数える
    @Select("SELECT EXISTS (SELECT 1 FROM questions WHERE name = #{name})")
    boolean existsQuestionByName(String name);

    // 削除の確認用。行をロックして全カラムを取る。論理削除済みも返す。なければ null。トランザクションの中で呼ぶ
    @Select("SELECT * FROM questions WHERE id = #{id} FOR UPDATE")
    Question getQuestionByIdForUpdate(int id);

    // 開催前・開催中の大会（削除済みを除く）の出題に入っているか
    @Select("SELECT EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id"
            + " WHERE ql.question_id = #{questionId} AND t.status IN ('before', 'ongoing') AND t.is_deleted = false)")
    boolean isQuestionInUpcomingTournament(int questionId);

    // 承認済みで未削除、かつ開催前・開催中の大会に入っていない問題を論理削除し、更新件数を返す
    @Update("UPDATE questions SET is_deleted = true, updated_at = current_timestamp, updated_user_id = #{updatedUserId}"
            + " WHERE id = #{id} AND is_deleted = false AND is_approved = true"
            + " AND NOT EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id"
            + " WHERE ql.question_id = #{id} AND t.status IN ('before', 'ongoing') AND t.is_deleted = false)")
    int deleteApprovedQuestion(@Param("id") int id, @Param("updatedUserId") int updatedUserId);

    // 承認待ち（結果を送信していないリクエストに入っている、または未審査・保留）の行があるか
    @Select("SELECT EXISTS (SELECT 1 FROM request_questions rq JOIN requests r ON r.id = rq.request_id"
            + " WHERE rq.question_id = #{questionId}"
            + " AND (r.reviewed_at IS NULL OR rq.question_status IN ('not_reviewed', 'pending')))")
    boolean isQuestionAwaitingReview(int questionId);

    // 未承認・未削除で、作成者本人が、承認待ち（上と同じ条件）でない問題を論理削除し、更新件数を返す
    @Update("UPDATE questions SET is_deleted = true, updated_at = current_timestamp, updated_user_id = #{userId}"
            + " WHERE id = #{id} AND is_deleted = false AND is_approved = false AND created_user_id = #{userId}"
            + " AND NOT EXISTS (SELECT 1 FROM request_questions rq JOIN requests r ON r.id = rq.request_id"
            + " WHERE rq.question_id = #{id}"
            + " AND (r.reviewed_at IS NULL OR rq.question_status IN ('not_reviewed', 'pending')))")
    int deleteUnapprovedQuestion(@Param("id") int id, @Param("userId") int userId);

    // 未承認・未削除で、作成者本人が、承認待ち（上と同じ条件）でない問題をリクエスト済み（下書きでない）にし、更新件数を返す
    @Update("UPDATE questions SET is_draft = false, updated_at = current_timestamp, updated_user_id = #{userId}"
            + " WHERE id = #{id} AND is_deleted = false AND is_approved = false AND created_user_id = #{userId}"
            + " AND NOT EXISTS (SELECT 1 FROM request_questions rq JOIN requests r ON r.id = rq.request_id"
            + " WHERE rq.question_id = #{id}"
            + " AND (r.reviewed_at IS NULL OR rq.question_status IN ('not_reviewed', 'pending')))")
    int markQuestionAsRequested(@Param("id") int id, @Param("userId") int userId);

    // リクエストで許可された問題を承認済みにする。承認は内容の編集ではないので、updated_at などは変えない
    @Update("UPDATE questions SET is_approved = true"
            + " WHERE id IN (SELECT question_id FROM request_questions"
            + " WHERE request_id = #{requestId} AND question_status = 'approved')")
    int approveRequestedQuestions(int requestId);

    // 編集の画面用。全カラムを取る。論理削除済みも返す。なければ null
    @Select("SELECT * FROM questions WHERE id = #{id}")
    Question getQuestionById(int id);

    // 編集のとき、自分以外に同じ名前の問題があるか。論理削除済みも数える
    @Select("SELECT EXISTS (SELECT 1 FROM questions WHERE name = #{name} AND id <> #{id})")
    boolean existsOtherQuestionByName(@Param("name") String name, @Param("id") int id);

    // 開催中・終了した大会の出題に入っているか。採点結果がテストケースを参照するので、削除済みの大会も含める
    @Select("SELECT EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id WHERE ql.question_id = #{questionId} AND t.status IN ('ongoing', 'after'))")
    boolean isQuestionInStartedTournament(int questionId);

    // 問題の内容を更新し、更新件数を返す。状態(is_draft・is_approved)は変えない。
    // 承認済みは管理者(admin = true)だけ、未承認は作成者本人だけが更新でき、開催中・終了した大会の問題は更新しない
    @Update("UPDATE questions SET name = #{q.name}, management_name = #{q.managementName}, difficulty = #{q.difficulty}, notes = #{q.notes},"
            + " statement = #{q.statement}, explanation_input = #{q.explanationInput}, explanation_output = #{q.explanationOutput},"
            + " updated_at = current_timestamp, updated_user_id = #{q.updatedUserId}"
            + " WHERE id = #{q.id} AND is_deleted = false"
            + " AND ((is_approved = true AND #{admin} = true) OR (is_approved = false AND created_user_id = #{q.updatedUserId}))"
            + " AND NOT EXISTS (SELECT 1 FROM question_list ql JOIN tournaments t ON t.id = ql.tournament_id WHERE ql.question_id = #{q.id} AND t.status IN ('ongoing', 'after'))")
    int updateQuestion(@Param("q") Question question, @Param("admin") boolean admin);
}
