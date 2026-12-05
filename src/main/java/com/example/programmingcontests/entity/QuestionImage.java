package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class QuestionImage {
    private int id;
    private int questionId;
    private String name; // UUID の文字列
    private String title;
    private String mimetype;
    private OffsetDateTime createdAt;
    private int createdUserId;
}
