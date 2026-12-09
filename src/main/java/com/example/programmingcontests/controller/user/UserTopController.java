package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.TournamentListService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.TournamentListViewModel;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/top")
public class UserTopController {
    private final TournamentListService tournamentListService;
    private final UserService userService;

    public UserTopController(TournamentListService tournamentListService, UserService userService) {
        this.tournamentListService = tournamentListService;
        this.userService = userService;
    }

    // 開催予定・開催中の大会の一覧。ログイン中のユーザーが出場登録済みの大会には、「参加予定」を出す
    @GetMapping
    public String top(@AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        List<TournamentListViewModel> tournaments =
                tournamentListService.getActiveTournaments(loginUser.getId());

        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("tournaments", tournaments);
        return "user/top";
    }
}