package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.form.TournamentForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 大会の入力エラーを受け、作成・編集の画面へリダイレクトして入力値とエラーの文言を渡す。
 * <p>
 * リダイレクトにするのは、エラーのあとに画面を再読み込みしてもフォームが二重に送信されないようにするため（PRG）。
 * ハンドラは controller が受け取った form を受け取れないので、リクエストのパラメータから form を作り直す。
 */
@ControllerAdvice
public class InvalidTournamentInputExceptionHandler {
    private static final Pattern UPDATE_PATH = Pattern.compile("^/admin/tournaments/(\\d+)$");

    @ExceptionHandler(InvalidTournamentInputException.class)
    public String handleInvalidTournamentInputException(InvalidTournamentInputException e,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        TournamentForm tournamentForm = new TournamentForm();
        new ServletRequestDataBinder(tournamentForm, "tournamentForm").bind(request);
        redirectAttributes.addFlashAttribute("tournamentForm", tournamentForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:" + formPath(request);
    }

    // 編集（POST /admin/tournaments/{id}）からなら編集画面へ、作成（POST /admin/tournaments）からなら作成画面へ戻す
    private String formPath(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        Matcher matcher = UPDATE_PATH.matcher(path);
        return matcher.matches() ? "/admin/tournaments/" + matcher.group(1) + "/edit" : "/admin/tournaments/new";
    }
}
