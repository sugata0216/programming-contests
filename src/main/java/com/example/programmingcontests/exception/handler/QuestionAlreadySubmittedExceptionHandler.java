package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.UserQuestionSubmissionApiController;
import com.example.programmingcontests.exception.QuestionAlreadySubmittedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 提出済みの問題にもう一度提出されたときに、409 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = UserQuestionSubmissionApiController.class)
public class QuestionAlreadySubmittedExceptionHandler {
    @ExceptionHandler(QuestionAlreadySubmittedException.class)
    public ResponseEntity<Map<String, String>> handleQuestionAlreadySubmittedException(QuestionAlreadySubmittedException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", e.getMessage()));
    }
}
