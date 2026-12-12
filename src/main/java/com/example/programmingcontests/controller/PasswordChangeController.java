package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.PasswordChangeForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/password/change")
public class PasswordChangeController {
    private final UserService userService;

    public PasswordChangeController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String form() {
        return "shared/password-change";
    }

    @PostMapping
    public String change(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @ModelAttribute PasswordChangeForm passwordChangeForm,
                         RedirectAttributes redirectAttributes) {
        userService.changePassword(passwordChangeForm, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "パスワードを変更しました");
        return "redirect:/password/change";
    }
}
