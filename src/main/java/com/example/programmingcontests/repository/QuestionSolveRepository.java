package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.*;
import com.example.programmingcontests.mapper.QuestionSolveMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class QuestionSolveRepository {
    private final QuestionSolveMapper questionSolveMapper;

    public QuestionSolveRepository(QuestionSolveMapper questionSolveMapper) {
        this.questionSolveMapper = questionSolveMapper;
    }

    public List<QuestionExecutionTestCaseDto> selectAllTestCases(int questionId) {
        return questionSolveMapper.selectAllTestCases(questionId);
    }

    public QuestionSolveDetailDto selectQuestionDetail(
            int tournamentId, int questionId) {
        return questionSolveMapper.selectQuestionDetail(tournamentId, questionId);
    }

    public int insertUserQuestionIfAbsent(
            int userId, int questionId, int tournamentId) {
        return questionSolveMapper.insertUserQuestionIfAbsent(
                userId, questionId, tournamentId);
    }

    public UserQuestionAnswerDto selectUserAnswer(
            int userId, int tournamentId, int questionId) {
        return questionSolveMapper.selectUserAnswer(
                userId, tournamentId, questionId);
    }

    public List<QuestionSectionDto> selectSections(int questionId) {
        return questionSolveMapper.selectSections(questionId);
    }

    public List<QuestionSampleTestCaseDto> selectSampleTestCases(
            int questionId) {
        return questionSolveMapper.selectSampleTestCases(questionId);
    }

    public List<QuestionImageDto> selectImages(int questionId) {
        return questionSolveMapper.selectImages(questionId);
    }
}
