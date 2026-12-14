package com.example.programmingcontests.controller;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.HistoryService;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/history")
public class AdminHistoryController {
    private final HistoryService historyService;
    private final UserService userService;

    public AdminHistoryController(HistoryService historyService, UserService userService) {
        this.historyService = historyService;
        this.userService = userService;
    }

    // 終了した大会の履歴。大会名と年度で絞り込める。結果が未公開の大会も含む
    // 年度は文字列で受け、数字でない値も 400 にせず、すべての年度として扱う
    @GetMapping
    public String list(@AuthenticationPrincipal LoginUserDetails loginUser,
                       @RequestParam(defaultValue = "") String keyword,
                       @RequestParam(required = false) String year,
                       Model model) {
        String trimmed = keyword.trim();
        Integer selectedYear = historyService.parseSelectableYear(year);

        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("tournaments", historyService.search(trimmed, selectedYear));
        model.addAttribute("years", historyService.years());
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("keyword", trimmed);
        return "admin/history-list";
    }

    // 終了した大会の、10位以内の順位・スコアと出題した問題。結果の公開前でも順位を表示する
    @GetMapping("/{url}")
    public String detail(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @PathVariable String url,
                         Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("detail", historyService.getDetail(url));
        return "admin/history-detail";
    }
}
