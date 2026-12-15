package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.HistoryService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/history")
public class UserHistoryController {
    private final HistoryService historyService;
    private final UserService userService;

    public UserHistoryController(HistoryService historyService, UserService userService) {
        this.historyService = historyService;
        this.userService = userService;
    }

    // 終了した大会の履歴。大会名と年度で絞り込める
    @GetMapping
    public String list(@AuthenticationPrincipal LoginUserDetails loginUser,
                       @RequestParam(defaultValue = "") String keyword,
                       @RequestParam(required = false) Integer year,
                       Model model) {
        String trimmed = keyword.trim();
        Integer selectedYear = historyService.selectableYear(year);
        List<TournamentHistoryViewModel> tournaments = historyService.search(trimmed, selectedYear);

        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("tournaments", tournaments);
        model.addAttribute("years", historyService.years());
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("keyword", trimmed);
        return "user/history-list";
    }

    // 結果が公開済みの大会の、10位以内の順位・自分の順位・出題された問題
    @GetMapping("/{url}")
    public String detail(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @PathVariable String url,
                         Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("detail", historyService.getUserDetail(url, loginUser.getId()));
        return "user/history-detail";
    }
}