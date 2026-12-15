package com.example.programmingcontests.dto;

import lombok.Data;

// Judge0 の判定を待っている結果1件
@Data
public class PendingSubmissionResultDto {
    private int id;
    private String judge0Token;
    // Judge0 の都合で実行できなかったときに、送り直してよい期間を過ぎたか
    private boolean retryExpired;
    // 送ってから同じ分数がたっても、判定が済んでいないか
    private boolean stalled;
}
