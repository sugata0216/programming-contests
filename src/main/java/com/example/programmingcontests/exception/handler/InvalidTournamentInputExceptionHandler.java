package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.form.TournamentForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 大会の入力エラーを受け、作成画面へリダイレクトして入力値とエラーの文言を渡す。
 * <p>
 * リダイレクトにするのは、エラーのあとに画面を再読み込みしてもフォームが二重に送信されないようにするため（PRG）。
 * ハンドラは controller が受け取った form を受け取れないので、リクエストのパラメータから form を作り直す。
 */
@ControllerAdvice
public class InvalidTournamentInputExceptionHandler {
    @ExceptionHandler(InvalidTournamentInputException.class)
    public String handleInvalidTournamentInputException(InvalidTournamentInputException e,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        TournamentForm tournamentForm = new TournamentForm();
        new ServletRequestDataBinder(tournamentForm, "tournamentForm").bind(request);
        redirectAttributes.addFlashAttribute("tournamentForm", tournamentForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/tournaments/new";
    }
}
