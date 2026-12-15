package com.example.programmingcontests.exception;

// 提出先の大会か問題がない。エントリーしていない、または問題を開いていないときも、この例外にする
public class SubmissionQuestionNotFoundException extends RuntimeException {
    public SubmissionQuestionNotFoundException(String message) {
        super(message);
    }
}
