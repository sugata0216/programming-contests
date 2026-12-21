package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.PasswordChangeForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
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
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) throws ServletException {
        userService.changePassword(passwordChangeForm, loginUser);
        // Spring Security が、/logout と同じようにセッションを破棄する。文言はリダイレクトのときに新しいセッションに入る
        request.logout();
        redirectAttributes.addFlashAttribute("successMessage",
                "パスワードを変更しました。新しいパスワードでログインしてください。");
        return "redirect:/login";
    }
}
