package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.TournamentNotFoundException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 大会が見つからない（存在しない、または削除済み）ときに、大会一覧へリダイレクトしてエラーの文言を渡す。
 */
@ControllerAdvice
public class TournamentNotFoundExceptionHandler {
    @ExceptionHandler(TournamentNotFoundException.class)
    public String handleTournamentNotFoundException(TournamentNotFoundException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/tournaments";
    }
}
