package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.form.QuestionRunForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.QuestionExecutionService;
import com.example.programmingcontests.viewmodel.TrialRunResultsViewModel;
import com.example.programmingcontests.viewmodel.TrialRunTokensViewModel;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/programmingContests/{url}/problems/{questionId}/run")
public class UserQuestionExecutionApiController {
    private final QuestionExecutionService questionExecutionService;

    public UserQuestionExecutionApiController(
            QuestionExecutionService questionExecutionService) {
        this.questionExecutionService = questionExecutionService;
    }

    @PostMapping
    public TrialRunTokensViewModel submit(
            @PathVariable String url,
            @PathVariable int questionId,
            @AuthenticationPrincipal LoginUserDetails loginUser,
            @RequestBody QuestionRunForm form) {
        return questionExecutionService.submit(
                url, questionId, loginUser.getId(), form);
    }

    @GetMapping
    public TrialRunResultsViewModel results(
            @PathVariable String url,
            @PathVariable int questionId,
            @AuthenticationPrincipal LoginUserDetails loginUser,
            @RequestParam(defaultValue = "") List<String> tokens) {
        return questionExecutionService.getResults(
                url, questionId, loginUser.getId(), tokens);
    }
}