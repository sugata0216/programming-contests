package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidQuestionInputException;
import com.example.programmingcontests.form.QuestionForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;

/**
 * 問題の入力エラーを受け、登録画面へリダイレクトして入力値とエラーの文言を渡す。
 * <p>
 * リダイレクトにするのは、エラーのあとに画面を再読み込みしてもフォームが二重に送信されないようにするため（PRG）。
 * ハンドラは controller が受け取った form を受け取れないので、リクエストのパラメータから form を作り直す。
 * ファイルはセッションを通せないため捨てる（画像は選び直してもらう）。
 */
@ControllerAdvice
public class InvalidQuestionInputExceptionHandler {
    @ExceptionHandler(InvalidQuestionInputException.class)
    public String handleInvalidQuestionInputException(InvalidQuestionInputException e,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        QuestionForm questionForm = new QuestionForm();
        new ServletRequestDataBinder(questionForm, "questionForm").bind(request);
        questionForm.setImages(new ArrayList<>());
        redirectAttributes.addFlashAttribute("questionForm", questionForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/questions/new";
    }
}
