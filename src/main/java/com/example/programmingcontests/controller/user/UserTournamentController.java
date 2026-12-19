package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.TournamentEntryService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.TournamentDetailViewModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/programmingContests")
public class UserTournamentController {
    private final TournamentEntryService tournamentEntryService;
    private final UserService userService;

    public UserTournamentController(TournamentEntryService tournamentEntryService, UserService userService) {
        this.tournamentEntryService = tournamentEntryService;
        this.userService = userService;
    }

    @GetMapping("/{url}")
    public String detail(@PathVariable String url,
                         @AuthenticationPrincipal LoginUserDetails loginUser,
                         Model model) {
        TournamentDetailViewModel detail = tournamentEntryService.getTournamentDetail(url, loginUser.getId());
        if (detail == null) return "redirect:/top";
        model.addAttribute("tournament", detail);
        model.addAttribute("loginUser", loginUser);
        return "user/tournament-detail";
    }

    @PostMapping("/{url}/entry")
    public String enter(@PathVariable String url,
                        @AuthenticationPrincipal LoginUserDetails loginUser,
                        RedirectAttributes redirectAttributes) {
        // メール認証がまだ、または有効期間が切れている利用者は、認証画面へ移す
        if (!userService.isMailVerified(loginUser)) {
            return "redirect:/programmingContests/" + url + "/email-verification";
        }
        if (tournamentEntryService.enterTournament(url, loginUser.getId())) {
            redirectAttributes.addFlashAttribute("successMessage", "大会にエントリーしました。");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "この大会にはエントリーできません。");
        }
        return "redirect:/programmingContests/" + url;
    }

    @PostMapping("/{url}/withdraw")
    public String withdraw(@PathVariable String url,
                           @AuthenticationPrincipal LoginUserDetails loginUser,
                           RedirectAttributes redirectAttributes) {
        if (tournamentEntryService.withdrawTournament(url, loginUser.getId())) {
            redirectAttributes.addFlashAttribute("successMessage", "大会への参加を辞退しました。");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "辞退は開始30分前まで可能です。");
        }
        return "redirect:/programmingContests/" + url;
    }
}
