package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.AdminScoreboardApiController;
import com.example.programmingcontests.exception.ScoreboardNotAvailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * スコアボードの API で、大会がないか始まっていないときに、404 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = AdminScoreboardApiController.class)
public class ScoreboardNotAvailableApiExceptionHandler {
    @ExceptionHandler(ScoreboardNotAvailableException.class)
    public ResponseEntity<Map<String, String>> handleScoreboardNotAvailableException(ScoreboardNotAvailableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
    }
}
