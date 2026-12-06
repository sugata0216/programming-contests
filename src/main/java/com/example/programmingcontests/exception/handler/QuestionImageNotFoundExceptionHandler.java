package com.example.programmingcontests.exception.handler;

import com.example.programmingcontests.exception.QuestionImageNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

// 画面用のハンドラはリダイレクトで返す決まりだが、画像は <img> から読み込まれるため、
// リダイレクトしても表示できない。この例外だけは、リダイレクトせず 404 を返す。
@ControllerAdvice
public class QuestionImageNotFoundExceptionHandler {
    @ExceptionHandler(QuestionImageNotFoundException.class)
    public ResponseEntity<Void> handleQuestionImageNotFoundException(QuestionImageNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }
}
