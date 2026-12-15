package com.example.programmingcontests.controller;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/menu")
public class AdminMenuController {
    private final UserService userService;

    public AdminMenuController(UserService userService) {
        this.userService = userService;
    }

    // 運営メニュー。大会運営と管理者がログイン後に最初に開く画面
    @GetMapping
    public String menu(@AuthenticationPrincipal LoginUserDetails loginUser,
                       Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "admin/menu";
    }
}