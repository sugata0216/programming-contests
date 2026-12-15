package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.EmailVerificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EmailVerificationController {
    private final EmailVerificationService emailVerificationService;

    public EmailVerificationController(EmailVerificationService emailVerificationService) {
        this.emailVerificationService = emailVerificationService;
    }

    // 大会の通知メールの URL。未ログインでも開ける。ログイン画面を通って、大会の詳細へ進む
    @GetMapping("/email-verification")
    public String verify(@RequestParam(required = false) String token,
                         @AuthenticationPrincipal LoginUserDetails loginUser,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        // 行き先は DB から読んだ大会の URL で作る（外部のサイトへ飛ばされないように、パラメータからは受け取らない）
        String destination = "/programmingContests/" + emailVerificationService.verify(token);
        if (loginUser != null && loginUser.getRole().equals("USER")) {
            return "redirect:" + destination;
        }
        session.setAttribute(SecurityConfig.LOGIN_DESTINATION, destination);
        redirectAttributes.addFlashAttribute("successMessage", "メール認証が完了しました。ログインしてください");
        return "redirect:/login";
    }
}
