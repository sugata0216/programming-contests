package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.GradingResultDto;
import com.example.programmingcontests.dto.PendingSubmissionResultDto;
import com.example.programmingcontests.dto.UngradedTestcaseDto;
import com.example.programmingcontests.entity.SubmissionResult;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SubmissionResultMapper {
    // 提出済みの解答のうち、結果の行がまだないテストケースを、提出の早い順に読む
    @Select("SELECT uq.id AS users_question_id, tc.id AS testcase_id, uq.answer AS source_code,"
            + " l.name AS language_name, l.judge0_language_id, tc.stdin, tc.expected_output"
            + " FROM users_questions uq"
            + " JOIN languages l ON l.id = uq.language_id"
            + " JOIN testcases tc ON tc.question_id = uq.question_id"
            + " WHERE uq.submitted_at IS NOT NULL"
            + " AND NOT EXISTS (SELECT 1 FROM submission_results sr"
            + " WHERE sr.users_question_id = uq.id AND sr.testcase_id = tc.id)"
            + " ORDER BY uq.submitted_at, uq.id, tc.display_order, tc.id LIMIT #{limit}")
    List<UngradedTestcaseDto> selectUngradedTestcases(int limit);

    // 同じテストケースの行がすでにあれば、その行を残す
    @Insert("<script>INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id) VALUES"
            + "<foreach collection='results' item='r' separator=','>"
            + "(#{r.usersQuestionId}, #{r.testcaseId}, #{r.judge0Token}, #{r.statusId})"
            + "</foreach> ON CONFLICT DO NOTHING</script>")
    void insertSubmissionResults(@Param("results") List<SubmissionResult> results);

    @Select("SELECT COUNT(*) FROM submission_results WHERE judged_at IS NULL")
    int countPendingResults();

    // retryMinutes は、送り直してよい期間（提出からの分数）と、判定を待つ期間（送ってからの分数）の両方に使う
    @Select("SELECT sr.id, sr.judge0_token,"
            + " uq.submitted_at + make_interval(mins => #{retryMinutes}) <= current_timestamp AS retry_expired,"
            + " sr.created_at + make_interval(mins => #{retryMinutes}) <= current_timestamp AS stalled"
            + " FROM submission_results sr JOIN users_questions uq ON uq.id = sr.users_question_id"
            + " WHERE sr.judged_at IS NULL ORDER BY sr.id LIMIT #{limit}")
    List<PendingSubmissionResultDto> selectPendingResults(@Param("retryMinutes") int retryMinutes, @Param("limit") int limit);

    @Update("UPDATE submission_results SET status_id = #{statusId}, stdout = #{stdout}, stderr = #{stderr},"
            + " compile_output = #{compileOutput}, judged_at = current_timestamp"
            + " WHERE id = #{id} AND judged_at IS NULL")
    void updateJudgedResult(SubmissionResult result);

    @Delete("DELETE FROM submission_results WHERE id = #{id} AND judged_at IS NULL")
    void deletePendingResult(int id);

    /**
     * 全テストケースの判定が済んだ解答のうち、得点がまだないものに得点を入れる。一度入れた得点は変えない。
     * 得点 = 難易度の配点 × 時間の倍率 × 正解したテストケースの割合（小数第2位を四捨五入）。
     * 時間の倍率は、問題を最初に開いてから提出するまでの1分ごとに 0.01 下がり、0.6 で止まる。
     * 分は、29秒までを切り捨て、30秒からを切り上げる。
     */
    @Update("""
            UPDATE users_questions uq
            SET score = ROUND(d.points
                              * GREATEST(1 - 0.01 * FLOOR(EXTRACT(EPOCH FROM uq.submitted_at - uq.opened_at) / 60 + 0.5), 0.6)
                              * graded.correct_count / graded.testcase_count, 1)
            FROM questions q
            JOIN difficulty d ON d.id = q.difficulty,
                 (SELECT answered.id,
                         COUNT(*) AS testcase_count,
                         COUNT(*) FILTER (WHERE sr.status_id = 3) AS correct_count
                  FROM users_questions answered
                  JOIN testcases tc ON tc.question_id = answered.question_id
                  LEFT JOIN submission_results sr
                         ON sr.users_question_id = answered.id AND sr.testcase_id = tc.id
                  WHERE answered.submitted_at IS NOT NULL
                    AND answered.score IS NULL
                  GROUP BY answered.id
                  HAVING COUNT(*) = COUNT(sr.judged_at)) graded
            WHERE q.id = uq.question_id
              AND graded.id = uq.id
              AND uq.score IS NULL
            """)
    void updateScores();

    // 自分が提出した解答の集計。公開済みの大会の、提出済みの解答がなければ null
    @Select("SELECT (SELECT COUNT(*) FROM testcases tc WHERE tc.question_id = uq.question_id) AS testcase_count,"
            + " (SELECT COUNT(*) FROM submission_results sr"
            + " WHERE sr.users_question_id = uq.id AND sr.judged_at IS NOT NULL) AS judged_count,"
            + " (SELECT COUNT(*) FROM submission_results sr"
            + " WHERE sr.users_question_id = uq.id AND sr.judged_at IS NOT NULL AND sr.status_id = 3) AS correct_count,"
            + " uq.score"
            + " FROM users_questions uq JOIN tournaments t ON t.id = uq.tournament_id"
            + " WHERE t.url = #{url} AND t.is_published = true AND t.is_deleted = false"
            + " AND uq.question_id = #{questionId} AND uq.user_id = #{userId} AND uq.submitted_at IS NOT NULL")
    GradingResultDto selectGradingResult(@Param("url") String url, @Param("questionId") int questionId,
                                         @Param("userId") int userId);
}
