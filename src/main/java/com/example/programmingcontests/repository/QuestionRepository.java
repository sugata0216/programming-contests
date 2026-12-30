package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.QuestionListItemDto;
import com.example.programmingcontests.dto.QuestionTournamentDto;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.mapper.QuestionMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class QuestionRepository {
    private final QuestionMapper questionMapper;

    public QuestionRepository(QuestionMapper questionMapper) {
        this.questionMapper = questionMapper;
    }

    public List<Question> getApprovedQuestions() {
        return questionMapper.getApprovedQuestions();
    }

    public List<QuestionListItemDto> getApprovedListItems(String keyword, Integer difficulty) {
        return questionMapper.getApprovedListItems(keyword, difficulty);
    }

    public List<QuestionTournamentDto> getQuestionTournaments() {
        return questionMapper.getQuestionTournaments();
    }

    public List<QuestionListItemDto> getDraftListItems(Integer createdUserId) {
        return questionMapper.getDraftListItems(createdUserId);
    }

    public List<QuestionListItemDto> getRequestedListItems(Integer createdUserId) {
        return questionMapper.getRequestedListItems(createdUserId);
    }

    public void insertQuestion(Question question) {
        questionMapper.insertQuestion(question);
    }

    public boolean existsQuestionByName(String name) {
        return questionMapper.existsQuestionByName(name);
    }

    public Question getQuestionByIdForUpdate(int id) {
        return questionMapper.getQuestionByIdForUpdate(id);
    }

    public boolean isQuestionInUpcomingTournament(int questionId) {
        return questionMapper.isQuestionInUpcomingTournament(questionId);
    }

    public int deleteApprovedQuestion(int id, int updatedUserId) {
        return questionMapper.deleteApprovedQuestion(id, updatedUserId);
    }

    public boolean isQuestionAwaitingReview(int questionId) {
        return questionMapper.isQuestionAwaitingReview(questionId);
    }

    public int deleteUnapprovedQuestion(int id, int userId) {
        return questionMapper.deleteUnapprovedQuestion(id, userId);
    }

    public int markQuestionAsRequested(int id, int userId) {
        return questionMapper.markQuestionAsRequested(id, userId);
    }

    public int approveRequestedQuestions(int requestId) {
        return questionMapper.approveRequestedQuestions(requestId);
    }

    public Question getQuestionById(int id) {
        return questionMapper.getQuestionById(id);
    }

    public boolean existsOtherQuestionByName(String name, int id) {
        return questionMapper.existsOtherQuestionByName(name, id);
    }

    public boolean isQuestionInStartedTournament(int questionId) {
        return questionMapper.isQuestionInStartedTournament(questionId);
    }

    public int updateQuestion(Question question, boolean admin) {
        return questionMapper.updateQuestion(question, admin);
    }
}
