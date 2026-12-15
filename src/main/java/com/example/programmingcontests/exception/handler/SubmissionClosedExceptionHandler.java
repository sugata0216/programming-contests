package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.UserQuestionSubmissionApiController;
import com.example.programmingcontests.exception.SubmissionClosedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 提出の受付が終わっているときに、409 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = UserQuestionSubmissionApiController.class)
public class SubmissionClosedExceptionHandler {
    @ExceptionHandler(SubmissionClosedException.class)
    public ResponseEntity<Map<String, String>> handleSubmissionClosedException(SubmissionClosedException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", e.getMessage()));
    }
}
