package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.PasswordResetForm;
import com.example.programmingcontests.form.PasswordResetRequestForm;
import com.example.programmingcontests.service.PasswordResetService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// パスワードを忘れたときの再設定。どの URL も未ログインで使う（SecurityConfig の /password/reset/**）
@Controller
@RequestMapping("/password/reset")
public class PasswordResetController {
    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    // メールアドレスを入力して、再設定の URL を申請する画面
    @GetMapping
    public String requestForm() {
        return "auth/password-reset-request";
    }

    // 再設定の URL をメールで送る。登録されていないアドレスでも同じ文言を出す
    @PostMapping
    public String request(@ModelAttribute PasswordResetRequestForm passwordResetRequestForm,
                          RedirectAttributes redirectAttributes) {
        passwordResetService.requestReset(passwordResetRequestForm);
        redirectAttributes.addFlashAttribute("successMessage",
                "入力したメールアドレスが登録されていれば、パスワード再設定用の URL を送りました");
        return "redirect:/password/reset";
    }

    // メールの URL から開く、新しいパスワードを入力する画面。トークンが使えなければ申請の画面へ戻す
    @GetMapping("/new")
    public String resetForm(@RequestParam(required = false) String token, Model model) {
        passwordResetService.checkToken(token);
        model.addAttribute("token", token);
        return "auth/password-reset";
    }

    // 新しいパスワードを設定し、ログイン画面へ移る
    @PostMapping("/new")
    public String reset(@ModelAttribute PasswordResetForm passwordResetForm) {
        passwordResetService.resetPassword(passwordResetForm);
        return "redirect:/login?reset";
    }
}
