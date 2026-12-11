package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.AdminQuestionController;
import com.example.programmingcontests.exception.InvalidQuestionRequestInputException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 問題一覧（運営側）へ戻すハンドラなので、運営側の問題の画面（AdminQuestionController）にだけ効かせる
@ControllerAdvice(assignableTypes = AdminQuestionController.class)
public class InvalidQuestionRequestInputExceptionHandler {
    // 問題一覧へ戻し、エラーの文言を表示させる
    @ExceptionHandler(InvalidQuestionRequestInputException.class)
    public String handleInvalidQuestionRequestInputException(InvalidQuestionRequestInputException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/questions";
    }
}
