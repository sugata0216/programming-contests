package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.service.HistoryService;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/history")
public class UserHistoryController {

    private final HistoryService historyService;

    public UserHistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(required = false) Integer year,
                       Model model) {
        String trimmed = keyword.trim();
        Integer selectedYear = historyService.selectableYear(year);
        List<TournamentHistoryViewModel> tournaments = historyService.search(trimmed, selectedYear);

        model.addAttribute("tournaments", tournaments);
        model.addAttribute("years", historyService.years());
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("keyword", trimmed);
        return "user/history-list";
    }
}