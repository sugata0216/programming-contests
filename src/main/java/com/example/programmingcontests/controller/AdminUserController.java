package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("users", userService.getAllUserViewModels(loginUser.getId()));
        return "admin/user-management";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable int id, UserRoleForm form,
                             @AuthenticationPrincipal LoginUserDetails loginUser) {
        userService.changeRole(id, form, loginUser.getId());
        return "redirect:/admin/users";
    }
}
