package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class QuestionServiceTest {
    private QuestionRepository questionRepository;
    private QuestionService questionService;

    @BeforeEach
    void setUp() {
        questionRepository = mock(QuestionRepository.class);
        questionService = new QuestionService(questionRepository);
    }

    private LoginUserDetails admin() {
        User user = new User();
        user.setId(1);
        user.setAdmin(true);
        return new LoginUserDetails(user);
    }

    private LoginUserDetails organizer() {
        User user = new User();
        user.setId(2);
        user.setOrganizer(true);
        return new LoginUserDetails(user);
    }

    @Test
    void 承認済みは作成者で絞り込まずリポジトリの結果をそのまま返す() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getApprovedQuestions()).thenReturn(questions);

        assertSame(questions, questionService.getApprovedQuestions());
    }

    @Test
    void 管理者の仮保存は全員分() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getDraftQuestions()).thenReturn(questions);

        assertSame(questions, questionService.getDraftQuestions(admin()));
        verify(questionRepository, never()).getDraftQuestionsByCreatedUserId(anyInt());
    }

    @Test
    void 大会運営の仮保存は自分の分だけ() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getDraftQuestionsByCreatedUserId(2)).thenReturn(questions);

        assertSame(questions, questionService.getDraftQuestions(organizer()));
        verify(questionRepository, never()).getDraftQuestions();
    }

    @Test
    void 管理者のリクエスト済みは全員分() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getRequestedQuestions()).thenReturn(questions);

        assertSame(questions, questionService.getRequestedQuestions(admin()));
        verify(questionRepository, never()).getRequestedQuestionsByCreatedUserId(anyInt());
    }

    @Test
    void 大会運営のリクエスト済みは自分の分だけ() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getRequestedQuestionsByCreatedUserId(2)).thenReturn(questions);

        assertSame(questions, questionService.getRequestedQuestions(organizer()));
        verify(questionRepository, never()).getRequestedQuestions();
    }
}
