package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

// 問題の承認リクエスト
@Data
public class Request {
    private int id;
    private String description;
    private OffsetDateTime createdAt;
    // 結果を送信するまでは NULL なので Integer にする
    private Integer reviewedUserId;
    private OffsetDateTime reviewedAt;
}
