package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.AdminQuestionController;
import com.example.programmingcontests.exception.InvalidQuestionEditInputException;
import com.example.programmingcontests.form.QuestionForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;

/**
 * 問題の編集の入力エラーを受け、編集の画面へリダイレクトして入力値とエラーの文言を渡す。
 * <p>
 * 登録の入力エラー（InvalidQuestionInputExceptionHandler）と同じく、リクエストのパラメータから form を作り直し、
 * ファイルは捨てる（画像は選び直してもらう）。
 */
@ControllerAdvice(assignableTypes = AdminQuestionController.class)
public class InvalidQuestionEditInputExceptionHandler {
    @ExceptionHandler(InvalidQuestionEditInputException.class)
    public String handleInvalidQuestionEditInputException(InvalidQuestionEditInputException e,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        QuestionForm questionForm = new QuestionForm();
        new ServletRequestDataBinder(questionForm, "questionForm").bind(request);
        questionForm.setImages(new ArrayList<>());
        redirectAttributes.addFlashAttribute("questionForm", questionForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/admin/questions/" + e.getQuestionId() + "/edit";
    }
}
