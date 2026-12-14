package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.AdminTrialRunApiController;
import com.example.programmingcontests.exception.InvalidTrialRunInputException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 試し実行の入力に誤りがあるときに、400 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = AdminTrialRunApiController.class)
public class InvalidTrialRunInputExceptionHandler {
    @ExceptionHandler(InvalidTrialRunInputException.class)
    public ResponseEntity<Map<String, String>> handleInvalidTrialRunInputException(InvalidTrialRunInputException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
    }
}
