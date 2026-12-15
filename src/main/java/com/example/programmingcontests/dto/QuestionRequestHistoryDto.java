package com.example.programmingcontests.dto;

import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 問題1問についての、チェックリクエスト1件分の履歴。
 * RequestMapper.getRequestHistory の結果を受け、QuestionService が ViewModel に詰め替える。
 */
@Data
public class QuestionRequestHistoryDto {
    private int requestId;
    /** リクエストの送信日時 */
    private OffsetDateTime requestedAt;
    private String description;
    /** request_questions.question_status */
    private String questionStatus;
    /** 拒否の理由（なければ null） */
    private String reviewReason;
    /** 結果を送信した管理者の名前（未送信なら null） */
    private String reviewerName;
    /** 結果の送信日時（未送信なら null） */
    private OffsetDateTime reviewedAt;
}
