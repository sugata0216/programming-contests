package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.user.EmailVerificationController;
import com.example.programmingcontests.exception.InvalidEmailVerificationTokenException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// ログイン画面へ戻すハンドラなので、認証 URL の処理（EmailVerificationController）にだけ効かせる
@ControllerAdvice(assignableTypes = EmailVerificationController.class)
public class InvalidEmailVerificationTokenExceptionHandler {
    @ExceptionHandler(InvalidEmailVerificationTokenException.class)
    public String handleInvalidEmailVerificationTokenException(InvalidEmailVerificationTokenException e,
                                                               RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/login";
    }
}
