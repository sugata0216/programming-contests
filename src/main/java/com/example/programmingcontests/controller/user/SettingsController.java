package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/settings")
public class SettingsController {
    private final UserService userService;

    public SettingsController(UserService userService) {
        this.userService = userService;
    }

    // 設定画面。パスワード変更とログアウトへの入口
    @GetMapping
    public String settings(@AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "user/settings"; // templates/user/settings.html
    }
}