package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class ModelAnswer {
    private int id;
    private int questionId;
    private int languageId;
    private String answer;
    private int createdUserId;
    private OffsetDateTime createdAt;
    // 更新されていなければ NULL なので Integer にする
    private Integer updatedUserId;
    private OffsetDateTime updatedAt;
}
