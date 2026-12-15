package com.example.programmingcontests.viewmodel;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

// 提出した解答の採点結果。finished は、全テストケースの判定が済んで得点が決まったか。score は、決まるまで null
@Data
@AllArgsConstructor
public class GradingResultViewModel {
    private boolean finished;
    private int correctCount;
    private int testcaseCount;
    private BigDecimal score;
}
