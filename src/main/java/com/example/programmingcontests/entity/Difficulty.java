package com.example.programmingcontests.entity;

import lombok.Data;

@Data
public class Difficulty {
    private int id;
    private String name;
    private int estimatedDuration;
    // 配点
    private int points;
}
