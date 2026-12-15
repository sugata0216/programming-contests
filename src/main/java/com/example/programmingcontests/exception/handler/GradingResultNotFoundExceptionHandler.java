package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.UserGradingResultApiController;
import com.example.programmingcontests.exception.GradingResultNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 採点結果が見つからないときに、404 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = UserGradingResultApiController.class)
public class GradingResultNotFoundExceptionHandler {
    @ExceptionHandler(GradingResultNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleGradingResultNotFoundException(GradingResultNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
    }
}
