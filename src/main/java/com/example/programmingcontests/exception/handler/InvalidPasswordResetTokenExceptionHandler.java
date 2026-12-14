package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.PasswordResetController;
import com.example.programmingcontests.exception.InvalidPasswordResetTokenException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 申請の画面へ戻すハンドラなので、パスワード再設定の画面（PasswordResetController）にだけ効かせる
@ControllerAdvice(assignableTypes = PasswordResetController.class)
public class InvalidPasswordResetTokenExceptionHandler {
    // URL が使えないので、申請の画面へ戻してやり直してもらう
    @ExceptionHandler(InvalidPasswordResetTokenException.class)
    public String handleInvalidPasswordResetTokenException(InvalidPasswordResetTokenException e,
                                                           RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/password/reset";
    }
}
