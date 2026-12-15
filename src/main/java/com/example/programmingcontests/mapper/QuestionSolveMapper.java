package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.*;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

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

    @Select("""
        SELECT answer, language_id, submitted_at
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
}
