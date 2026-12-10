package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.TournamentNotEditableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 下書きでない大会を編集しようとしたときに、大会一覧へリダイレクトしてエラーの文言を渡す。
 */
@ControllerAdvice
public class TournamentNotEditableExceptionHandler {
    @ExceptionHandler(TournamentNotEditableException.class)
    public String handleTournamentNotEditableException(TournamentNotEditableException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/tournaments";
    }
}
