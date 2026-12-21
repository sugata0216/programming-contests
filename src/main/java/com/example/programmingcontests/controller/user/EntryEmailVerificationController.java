package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.EmailVerificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/programmingContests/{url}/email-verification")
public class EntryEmailVerificationController {
    private final EmailVerificationService emailVerificationService;

    public EntryEmailVerificationController(EmailVerificationService emailVerificationService) {
        this.emailVerificationService = emailVerificationService;
    }

    // メール認証の画面。送り先は、ログイン中の利用者の登録アドレス
    @GetMapping
    public String form(@PathVariable String url,
                       @AuthenticationPrincipal LoginUserDetails loginUser,
                       Model model) {
        model.addAttribute("mail", loginUser.getMail());
        model.addAttribute("tournamentUrl", url);
        return "user/email-verification";
    }

    // 認証メールを送る。入力欄の値は使わず、ログイン中の利用者のアドレスに送る
    @PostMapping
    public String send(@PathVariable String url,
                       @AuthenticationPrincipal LoginUserDetails loginUser,
                       RedirectAttributes redirectAttributes) {
        if (emailVerificationService.sendEntryVerificationMail(loginUser, url)) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "認証メールを送信しています。届くまで少し時間がかかることがあります。"
                            + "届かない場合は、迷惑メールフォルダを確認してから、もう一度送信してください。");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "この大会の認証メールは送信できません。");
        }
        return "redirect:/programmingContests/" + url + "/email-verification";
    }
}