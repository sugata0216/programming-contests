package com.example.programmingcontests.controller;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.QuestionService;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/questions")
public class AdminQuestionController {
    private final QuestionService questionService;
    private final UserService userService;

    public AdminQuestionController(QuestionService questionService, UserService userService) {
        this.questionService = questionService;
        this.userService = userService;
    }

    // 3つのタブの一覧をまとめて渡し、タブの切り替えは画面で行う
    @GetMapping
    public String list(@AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("approvedQuestions", questionService.getApprovedQuestions());
        model.addAttribute("draftQuestions", questionService.getDraftQuestions(loginUser));
        model.addAttribute("requestedQuestions", questionService.getRequestedQuestions(loginUser));
        return "admin/question-list";
    }
}
