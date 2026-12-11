package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.form.SignupForm;
import com.example.programmingcontests.service.SignupService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/signup")
public class SignupController {
    private final SignupService signupService;

    public SignupController(SignupService signupService) {
        this.signupService = signupService;
    }

    @GetMapping("/email")
    public String emailForm(Model model) {
        if (!model.containsAttribute("signupForm")) {
            model.addAttribute("signupForm", new SignupForm());
        }
        return "auth/signup-email";
    }

    @PostMapping("/email")
    public String sendEmail(@ModelAttribute SignupForm signupForm,
                            RedirectAttributes redirectAttributes) {
        signupService.sendVerificationMail(signupForm.getEmail());
        redirectAttributes.addFlashAttribute("successMessage",
                "認証メールを送信しました。メール内のURLから登録を続けてください。");
        return "redirect:/signup/email";
    }

    @GetMapping("/complete")
    public String signupForm(@RequestParam String token, Model model) {
        String verifiedEmail = signupService.getEmailForUsableToken(token);
        SignupForm signupForm = model.containsAttribute("signupForm")
                ? (SignupForm) model.getAttribute("signupForm") : new SignupForm();
        // 表示値は認証済みトークンのメールアドレスで上書きし、利用者の改変値を採用しない。
        signupForm.setEmail(verifiedEmail);
        model.addAttribute("signupForm", signupForm);
        model.addAttribute("token", token);
        return "auth/signup";
    }

    @PostMapping("/complete")
    public String complete(@RequestParam String token,
                           @ModelAttribute SignupForm signupForm,
                           RedirectAttributes redirectAttributes) {
        signupService.completeSignup(token, signupForm.getName(), signupForm.getPassword());
        redirectAttributes.addFlashAttribute("successMessage", "アカウントを登録しました。ログインしてください。");
        return "redirect:/login";
    }
}
