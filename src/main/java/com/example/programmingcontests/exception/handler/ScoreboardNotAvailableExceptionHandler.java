package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.AdminTournamentController;
import com.example.programmingcontests.exception.ScoreboardNotAvailableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * スコアボードの画面を開けないときに、大会一覧へリダイレクトしてエラーの文言を渡す。
 */
@ControllerAdvice(assignableTypes = AdminTournamentController.class)
public class ScoreboardNotAvailableExceptionHandler {
    @ExceptionHandler(ScoreboardNotAvailableException.class)
    public String handleScoreboardNotAvailableException(ScoreboardNotAvailableException e,
                                                        RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/tournaments";
    }
}
