package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.AdminTournamentController;
import com.example.programmingcontests.exception.TournamentResultNotPublishableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 大会の結果を公開できないときに、公開のボタンがある大会履歴詳細へリダイレクトしてエラーの文言を渡す。
 */
@ControllerAdvice(assignableTypes = AdminTournamentController.class)
public class TournamentResultNotPublishableExceptionHandler {
    @ExceptionHandler(TournamentResultNotPublishableException.class)
    public String handleTournamentResultNotPublishableException(TournamentResultNotPublishableException e,
                                                                RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        redirectAttributes.addAttribute("url", e.getTournamentUrl());
        return "redirect:/admin/history/{url}";
    }
}
