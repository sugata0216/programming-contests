package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.InvalidPasswordChangeInputException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class InvalidPasswordChangeInputExceptionHandler {

    // 変更画面へ戻し、エラーの文言を表示させる。入力値はすべてパスワードなので渡さない
    @ExceptionHandler(InvalidPasswordChangeInputException.class)
    public String handleInvalidPasswordChangeInputException(
        InvalidPasswordChangeInputException e,
        RedirectAttributes redirectAttributes
    ) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:/password/change";
    }
}
