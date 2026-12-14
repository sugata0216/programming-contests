package com.example.programmingcontests.dto;

import lombok.Data;

@Data
public class TournamentProblemDto {
    private int questionId;
    private int questionOrder;
    private String questionName;
    private String difficultyName;
    private int estimatedDuration;
    private boolean submitted;
    private String difficultyClass;
}