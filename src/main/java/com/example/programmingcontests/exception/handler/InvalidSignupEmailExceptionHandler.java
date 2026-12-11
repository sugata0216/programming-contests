package com.example.programmingcontests.exception.handler;
import com.example.programmingcontests.exception.InvalidSignupEmailException;
import com.example.programmingcontests.form.EmailSignupForm;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 入力値を保持し、メールアドレス登録画面へエラーを返す。 */
@ControllerAdvice
public class InvalidSignupEmailExceptionHandler {
    @ExceptionHandler(InvalidSignupEmailException.class)
    public String handleInvalidSignupEmailException(
            InvalidSignupEmailException e,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        EmailSignupForm emailSignupForm = new EmailSignupForm();
        new ServletRequestDataBinder(emailSignupForm, "emailSignupForm").bind(request);
        redirectAttributes.addFlashAttribute("emailSignupForm", emailSignupForm);
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/signup/email";
    }
}
