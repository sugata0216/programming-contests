package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;

@ControllerAdvice
public class UserNotFoundExceptionHandler {
    // 操作した元のページへ戻し、エラーの文言を表示させる
    @ExceptionHandler(UserNotFoundException.class)
    public String handleUserNotFoundException(UserNotFoundException e, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:" + refererPath(request);
    }

    // 外部のサイトへ飛ばさないよう、Referer のパスだけを使う
    private String refererPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) {
            return "/";
        }
        try {
            String path = URI.create(referer).getRawPath();
            return (path == null || path.isEmpty() || !path.startsWith("/") || path.startsWith("//")) ? "/" : path;
        } catch (IllegalArgumentException ex) {
            return "/";
        }
    }
}
