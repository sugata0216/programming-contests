package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidSignupInputException;
import com.example.programmingcontests.form.SignupForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 入力値を画面に戻し、Serviceから受け取った検証メッセージを表示する。 */
@ControllerAdvice
public class InvalidSignupInputExceptionHandler {
    @ExceptionHandler(InvalidSignupInputException.class)
    public String handleInvalidSignupInputException(
            InvalidSignupInputException e,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        SignupForm signupForm = new SignupForm();
        new ServletRequestDataBinder(signupForm, "signupForm").bind(request);
        // パスワードはフラッシュ属性へ保存せず、再入力してもらう。
        signupForm.setPassword(null);
        redirectAttributes.addFlashAttribute("signupForm", signupForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        redirectAttributes.addAttribute("token", request.getParameter("token"));
        return "redirect:/signup/complete";
    }
}
