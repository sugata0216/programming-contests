package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

// パスワード再設定のトークン（reset_tokens）。token には URL に入れるトークンの SHA-256 を保存する
@Data
public class ResetToken {
    private int id;
    private String token;
    private OffsetDateTime expiredDate;
    private int userId;
    private OffsetDateTime createdAt;
}
