package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.*;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface QuestionSolveMapper {
    @Select("""
        SELECT stdin, expected_output
        FROM testcases
        WHERE question_id = #{questionId}
        ORDER BY display_order
        """)
    List<QuestionExecutionTestCaseDto> selectAllTestCases(
            @Param("questionId") int questionId);

    @Select("""
        SELECT q.id,
               ql.question_order,
               q.name,
               d.name AS difficulty_name,
               q.statement,
               q.explanation_input,
               q.explanation_output
        FROM question_list ql
        JOIN questions q ON q.id = ql.question_id
        JOIN difficulty d ON d.id = q.difficulty
        WHERE ql.tournament_id = #{tournamentId}
          AND q.id = #{questionId}
          AND q.is_approved = true
          AND q.is_deleted = false
        """)
    QuestionSolveDetailDto selectQuestionDetail(
            @Param("tournamentId") int tournamentId,
            @Param("questionId") int questionId);

    @Insert("""
        INSERT INTO users_questions (user_id, question_id, tournament_id)
        VALUES (#{userId}, #{questionId}, #{tournamentId})
        ON CONFLICT (user_id, question_id, tournament_id) DO NOTHING
        """)
    int insertUserQuestionIfAbsent(
            @Param("userId") int userId,
            @Param("questionId") int questionId,
            @Param("tournamentId") int tournamentId);

    // 開いただけの行は id のほかがすべて NULL になる。MyBatis は全列が NULL の行を null で返すので、id も取得する
    @Select("""
        SELECT id, answer, language_id, submitted_at
        FROM users_questions
        WHERE user_id = #{userId}
          AND tournament_id = #{tournamentId}
          AND question_id = #{questionId}
        """)
    UserQuestionAnswerDto selectUserAnswer(
            @Param("userId") int userId,
            @Param("tournamentId") int tournamentId,
            @Param("questionId") int questionId);

    @Select("""
        SELECT name, content
        FROM sections
        WHERE question_id = #{questionId}
        ORDER BY display_order
        """)
    List<QuestionSectionDto> selectSections(
            @Param("questionId") int questionId);

    @Select("""
        SELECT stdin, expected_output
        FROM testcases
        WHERE question_id = #{questionId}
          AND is_sample = true
        ORDER BY display_order
        """)
    List<QuestionSampleTestCaseDto> selectSampleTestCases(
            @Param("questionId") int questionId);

    @Select("""
        SELECT CAST(name AS varchar) AS name, title, mimetype
        FROM question_images
        WHERE question_id = #{questionId}
        ORDER BY id
        """)
    List<QuestionImageDto> selectImages(
            @Param("questionId") int questionId);

    // まだ提出していない問題で、大会が開催中かつ制限時間内のときだけ解答を保存する。更新した件数を返す
    // 同時に提出されても、後の UPDATE は先の完了を待って submitted_at を見直すので、保存されるのは先の解答だけ
    @Update("""
        UPDATE users_questions uq
        SET answer = #{answer}, language_id = #{languageId}, submitted_at = current_timestamp
        FROM tournaments t
        WHERE t.id = uq.tournament_id
          AND uq.user_id = #{userId}
          AND uq.tournament_id = #{tournamentId}
          AND uq.question_id = #{questionId}
          AND uq.submitted_at IS NULL
          AND t.is_published = true
          AND t.is_deleted = false
          AND t.status = 'ongoing'
          AND current_timestamp < t.date + make_interval(mins => t.time_limit)
        """)
    int submitAnswer(
            @Param("userId") int userId,
            @Param("tournamentId") int tournamentId,
            @Param("questionId") int questionId,
            @Param("languageId") int languageId,
            @Param("answer") String answer);

    // 大会の出題数と、そのうち利用者が提出した問題の数
    @Select("""
        SELECT COUNT(uq.submitted_at) AS submitted_count, COUNT(*) AS question_count
        FROM question_list ql
        JOIN questions q ON q.id = ql.question_id
        LEFT JOIN users_questions uq
               ON uq.tournament_id = ql.tournament_id
              AND uq.question_id = ql.question_id
              AND uq.user_id = #{userId}
        WHERE ql.tournament_id = #{tournamentId}
          AND q.is_deleted = false
        """)
    QuestionSubmissionCountDto selectSubmissionCount(
            @Param("userId") int userId,
            @Param("tournamentId") int tournamentId);
}
