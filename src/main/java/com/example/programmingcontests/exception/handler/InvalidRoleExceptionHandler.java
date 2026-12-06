package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidRoleException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class InvalidRoleExceptionHandler {
    // ユーザー一覧へ戻し、エラーの文言を表示させる
    @ExceptionHandler(InvalidRoleException.class)
    public String handleInvalidRoleException(InvalidRoleException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/users";
    }
}
