package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.AnswerGradingService;
import com.example.programmingcontests.viewmodel.GradingResultViewModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 自分が提出した解答の採点結果を JSON で返す API。 */
@RestController
@RequestMapping("/api/programmingContests/{url}/problems/{questionId}/result")
public class UserGradingResultApiController {
    private final AnswerGradingService answerGradingService;

    public UserGradingResultApiController(AnswerGradingService answerGradingService) {
        this.answerGradingService = answerGradingService;
    }

    @GetMapping
    public GradingResultViewModel getGradingResult(@PathVariable String url, @PathVariable int questionId,
                                                   @AuthenticationPrincipal LoginUserDetails loginUser) {
        return answerGradingService.getGradingResult(url, questionId, loginUser.getId());
    }
}
