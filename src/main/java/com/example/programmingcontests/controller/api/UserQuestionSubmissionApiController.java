package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.form.QuestionRunForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.QuestionSubmissionService;
import com.example.programmingcontests.viewmodel.QuestionSubmissionViewModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 大会の問題の解答を提出する API。画面を移らずに、提出の結果を JSON で返す。 */
@RestController
@RequestMapping("/api/programmingContests/{url}/problems/{questionId}/submission")
public class UserQuestionSubmissionApiController {
    private final QuestionSubmissionService questionSubmissionService;

    public UserQuestionSubmissionApiController(QuestionSubmissionService questionSubmissionService) {
        this.questionSubmissionService = questionSubmissionService;
    }

    @PostMapping
    public QuestionSubmissionViewModel submit(@PathVariable String url, @PathVariable int questionId,
                                              @AuthenticationPrincipal LoginUserDetails loginUser,
                                              @RequestBody QuestionRunForm form) {
        return questionSubmissionService.submit(url, questionId, loginUser.getId(), form);
    }
}
