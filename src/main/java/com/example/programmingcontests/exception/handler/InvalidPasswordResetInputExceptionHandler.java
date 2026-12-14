package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.PasswordResetController;
import com.example.programmingcontests.exception.InvalidPasswordResetInputException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 再設定の画面へ戻すハンドラなので、パスワード再設定の画面（PasswordResetController）にだけ効かせる
@ControllerAdvice(assignableTypes = PasswordResetController.class)
public class InvalidPasswordResetInputExceptionHandler {
    // トークン付きの再設定の画面へ戻し、エラーの文言を表示させる。入力値はパスワードなので渡さない
    @ExceptionHandler(InvalidPasswordResetInputException.class)
    public String handleInvalidPasswordResetInputException(InvalidPasswordResetInputException e,
                                                           RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        redirectAttributes.addAttribute("token", e.getToken());
        return "redirect:/password/reset/new";
    }
}
