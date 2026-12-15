package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.UserQuestionSubmissionApiController;
import com.example.programmingcontests.exception.SubmissionQuestionNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 提出先の問題が見つからないときに、404 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = UserQuestionSubmissionApiController.class)
public class SubmissionQuestionNotFoundExceptionHandler {
    @ExceptionHandler(SubmissionQuestionNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleSubmissionQuestionNotFoundException(SubmissionQuestionNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
    }
}
