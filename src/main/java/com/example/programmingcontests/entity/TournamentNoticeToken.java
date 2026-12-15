package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

// 大会の通知メールに入れる認証 URL のトークン（tournament_notice_tokens）。利用者と大会の組ごとに1つ
@Data
public class TournamentNoticeToken {
    private int id;
    private int userId;
    private int tournamentId;
    // URL に入れるトークンの SHA-256
    private String tokenHash;
    private OffsetDateTime createdAt;
}
