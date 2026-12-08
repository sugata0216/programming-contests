package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class Tournament {
    private int id;
    private String name;
    private OffsetDateTime date;
    private String description;
    private int timeLimit;
    // 設定しなければ NULL なので Integer にする
    private Integer stopRemainingTime;
    private String status;
    private String url;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private boolean isPublished;
    private boolean isDeleted;
}
