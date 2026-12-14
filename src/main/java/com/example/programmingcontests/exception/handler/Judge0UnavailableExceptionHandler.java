package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.controller.api.AdminTrialRunApiController;
import com.example.programmingcontests.exception.Judge0UnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 試し実行で Judge0 につながらないときに、503 とエラーの文言を JSON で返す。
 */
@RestControllerAdvice(assignableTypes = AdminTrialRunApiController.class)
public class Judge0UnavailableExceptionHandler {
    @ExceptionHandler(Judge0UnavailableException.class)
    public ResponseEntity<Map<String, String>> handleJudge0UnavailableException(Judge0UnavailableException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("message", "実行サーバーにつながりませんでした。しばらくしてからもう一度試してください"));
    }
}
