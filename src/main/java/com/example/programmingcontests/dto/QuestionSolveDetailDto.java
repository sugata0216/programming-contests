package com.example.programmingcontests.dto;

import lombok.Data;

@Data
public class QuestionSolveDetailDto {
    private int id;
    private int questionOrder;
    private String name;
    private String difficultyName;
    private String statement;
    private String explanationInput;
    private String explanationOutput;
}