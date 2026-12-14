package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.AdminTournamentController;
import com.example.programmingcontests.exception.TournamentNotPublishableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 大会を公開できないときに、大会一覧へリダイレクトしてエラーの文言を渡す。
 */
@ControllerAdvice(assignableTypes = AdminTournamentController.class)
public class TournamentNotPublishableExceptionHandler {
    @ExceptionHandler(TournamentNotPublishableException.class)
    public String handleTournamentNotPublishableException(TournamentNotPublishableException e,
                                                          RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/tournaments";
    }
}
