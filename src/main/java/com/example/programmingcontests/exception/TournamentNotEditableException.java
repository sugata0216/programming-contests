package com.example.programmingcontests.exception;

// 下書きでない（公開済み・開催中・終了）ので、大会を編集できない
public class TournamentNotEditableException extends RuntimeException {
    public TournamentNotEditableException(String message) {
        super(message);
    }
}
