package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class Question {
    private int id;
    private String name;
    // 管理用の名称。運営側だけに表示する。なければ null
    private String managementName;
    private int difficulty;
    private String notes;
    private String statement;
    private String explanationInput;
    private String explanationOutput;
    private boolean isDraft;
    private boolean isApproved;
    private OffsetDateTime createdAt;
    private int createdUserId;
    private OffsetDateTime updatedAt;
    // 更新されていなければ NULL なので Integer にする
    private Integer updatedUserId;
    private boolean isDeleted;
}
