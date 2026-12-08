package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.form.TournamentForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * URL の重複を受け、作成画面へリダイレクトして URL を含む入力値とエラーの文言を渡す。
 * <p>
 * 入力エラー（{@link InvalidTournamentInputExceptionHandler}）と分けているのは、URL の重複が、
 * 入力する時点ではわかりようのない、すでにある大会とのぶつかりだから。
 * 入力の書き方の誤りではないので、入力値はそのまま残し、URL だけ直してもらう。
 */
@ControllerAdvice
public class DuplicateTournamentUrlExceptionHandler {
    @ExceptionHandler(DuplicateTournamentUrlException.class)
    public String handleDuplicateTournamentUrlException(DuplicateTournamentUrlException e,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        TournamentForm tournamentForm = new TournamentForm();
        new ServletRequestDataBinder(tournamentForm, "tournamentForm").bind(request);
        redirectAttributes.addFlashAttribute("tournamentForm", tournamentForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/tournaments/new";
    }
}
