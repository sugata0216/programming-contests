package com.example.programmingcontests.exception;

// 大会が開催中でないか制限時間を過ぎていて、提出を受け付けられない
public class SubmissionClosedException extends RuntimeException {
    public SubmissionClosedException(String message) {
        super(message);
    }
}
