package com.example.programmingcontests.dto;

import lombok.Data;

import java.math.BigDecimal;

// 提出した解答1件の採点結果の集計
@Data
public class GradingResultDto {
    private int testcaseCount;
    private int judgedCount;
    private int correctCount;
    // 得点。まだ計算していなければ null
    private BigDecimal score;
}
