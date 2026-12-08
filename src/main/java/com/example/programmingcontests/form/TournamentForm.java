package com.example.programmingcontests.form;

import lombok.Data;

@Data
public class TournamentForm {
    private String name;
    // datetime-local の値（例: 2099-04-01T10:00）
    private String date;
    private Integer timeLimit;
    private String description;
    private String url;
    private Integer stopRemainingTime;
}
