package com.example.programmingcontests.dto;

import lombok.Data;

/**
 * チェックリクエストに含まれる問題1問分の判断の結果。
 * RequestMapper.getReviewResults の結果を受け、結果のメールを作るのに使う。
 */
@Data
public class ReviewResultDto {
    private String questionName;
    /** request_questions.question_status（approved か not_approved） */
    private String questionStatus;
    /** 拒否の理由（許可のときは null） */
    private String reviewReason;
    /** 問題を作成したユーザーのメールアドレス（結果のメールの宛先） */
    private String creatorMail;
}
