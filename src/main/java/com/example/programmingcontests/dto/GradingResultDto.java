package com.example.programmingcontests.dto;

import lombok.Data;

// 提出した解答1件の採点結果の集計
@Data
public class GradingResultDto {
    private int testcaseCount;
    private int judgedCount;
    private int correctCount;
}
