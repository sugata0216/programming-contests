package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.UserQuestionSubmissionApiController;
import com.example.programmingcontests.exception.InvalidSubmissionInputException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 提出されたコードか言語に誤りがあるときに、400 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = UserQuestionSubmissionApiController.class)
public class InvalidSubmissionInputExceptionHandler {
    @ExceptionHandler(InvalidSubmissionInputException.class)
    public ResponseEntity<Map<String, String>> handleInvalidSubmissionInputException(InvalidSubmissionInputException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
    }
}
