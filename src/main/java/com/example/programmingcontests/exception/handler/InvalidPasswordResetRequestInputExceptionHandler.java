package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.PasswordResetController;
import com.example.programmingcontests.exception.InvalidPasswordResetRequestInputException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 申請の画面へ戻すハンドラなので、パスワード再設定の画面（PasswordResetController）にだけ効かせる
@ControllerAdvice(assignableTypes = PasswordResetController.class)
public class InvalidPasswordResetRequestInputExceptionHandler {
    // 申請の画面へ戻し、エラーの文言と入力したメールアドレスを表示させる
    @ExceptionHandler(InvalidPasswordResetRequestInputException.class)
    public String handleInvalidPasswordResetRequestInputException(InvalidPasswordResetRequestInputException e,
                                                                  HttpServletRequest request,
                                                                  RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        redirectAttributes.addFlashAttribute("email", request.getParameter("email"));
        return "redirect:/password/reset";
    }
}
