package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.AdminHistoryController;
import com.example.programmingcontests.exception.TournamentHistoryNotFoundException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 大会履歴一覧へ戻すハンドラなので、運営側の大会履歴(AdminHistoryController)にだけ効かせる
@ControllerAdvice(assignableTypes = AdminHistoryController.class)
public class TournamentHistoryNotFoundExceptionHandler {
    // 大会履歴一覧へ戻し、エラーの文言を表示させる
    @ExceptionHandler(TournamentHistoryNotFoundException.class)
    public String handleTournamentHistoryNotFoundException(TournamentHistoryNotFoundException e,
                                                           RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/history";
    }
}
