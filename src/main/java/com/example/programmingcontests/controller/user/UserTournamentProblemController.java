package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.QuestionSolveService;
import com.example.programmingcontests.service.TournamentProblemListService;
import com.example.programmingcontests.viewmodel.QuestionSolveViewModel;
import com.example.programmingcontests.viewmodel.TournamentProblemListViewModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/programmingContests/{url}/problems")
public class UserTournamentProblemController {
    private final TournamentProblemListService tournamentProblemListService;
    private final QuestionSolveService questionSolveService;

    public UserTournamentProblemController(
            TournamentProblemListService tournamentProblemListService,
            QuestionSolveService questionSolveService) {
        this.tournamentProblemListService = tournamentProblemListService;
        this.questionSolveService = questionSolveService;
    }

    @GetMapping
    public String list(
            @PathVariable String url,
            @AuthenticationPrincipal LoginUserDetails loginUser,
            Model model) {
        TournamentProblemListViewModel viewModel =
                tournamentProblemListService.getProblemList(url, loginUser.getId());

        if (viewModel == null) {
            return "redirect:/programmingContests/" + url;
        }

        model.addAttribute("tournament", viewModel);
        model.addAttribute("problems", viewModel.getProblems());
        model.addAttribute("difficulties", viewModel.getDifficulties());
        model.addAttribute("loginUser", loginUser);
        return "user/question-list";
    }

    // 大会内の問題詳細・コード入力画面
    @GetMapping("/{questionId}")
    public String detail(
            @PathVariable String url,
            @PathVariable int questionId,
            @AuthenticationPrincipal LoginUserDetails loginUser,
            Model model) {
        QuestionSolveViewModel viewModel =
                questionSolveService.getQuestionDetail(url, questionId, loginUser.getId());

        if (viewModel == null) {
            return "redirect:/programmingContests/" + url + "/problems";
        }

        model.addAttribute("solve", viewModel);
        model.addAttribute("loginUser", loginUser);
        return "user/question-solve";
    }
}