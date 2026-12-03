package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QuestionService {
    private final QuestionRepository questionRepository;

    public QuestionService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    // 承認済みの問題は、大会運営も管理者もすべて見られる
    public List<Question> getApprovedQuestions() {
        return questionRepository.getApprovedQuestions();
    }

    // 仮保存の問題は、管理者はすべて、それ以外（大会運営）は自分が作った問題だけ見られる
    public List<Question> getDraftQuestions(LoginUserDetails loginUser) {
        if (loginUser.getRole().equals("ADMIN")) {
            return questionRepository.getDraftQuestions();
        }
        return questionRepository.getDraftQuestionsByCreatedUserId(loginUser.getId());
    }

    // リクエスト済みの問題は、管理者はすべて、それ以外（大会運営）は自分が作った問題だけ見られる
    public List<Question> getRequestedQuestions(LoginUserDetails loginUser) {
        if (loginUser.getRole().equals("ADMIN")) {
            return questionRepository.getRequestedQuestions();
        }
        return questionRepository.getRequestedQuestionsByCreatedUserId(loginUser.getId());
    }
}
