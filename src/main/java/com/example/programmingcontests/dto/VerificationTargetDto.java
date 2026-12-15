package com.example.programmingcontests.dto;

import lombok.Data;

/**
 * 認証 URL のトークンが指す、利用者と大会。
 * TournamentNoticeTokenMapper.getVerificationTarget の結果を受ける。
 */
@Data
public class VerificationTargetDto {
    private int userId;
    /** 大会に付随する URL（tournaments.url） */
    private String tournamentUrl;
}
