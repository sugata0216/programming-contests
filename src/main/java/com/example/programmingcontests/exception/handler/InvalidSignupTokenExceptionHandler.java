package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidSignupTokenException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 認証リンクの問題を受け、メールアドレス登録画面へ戻してエラーを表示する。
 * パスワードなどの入力値はフラッシュ属性へ戻さない。
 */
@ControllerAdvice
public class InvalidSignupTokenExceptionHandler {
    @ExceptionHandler(InvalidSignupTokenException.class)
    public String handleInvalidSignupTokenException(
            InvalidSignupTokenException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/signup/email";
    }
}