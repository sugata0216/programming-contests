package com.example.programmingcontests.viewmodel;

import lombok.AllArgsConstructor;
import lombok.Data;

// 提出した解答の採点結果。finished は、全テストケースの判定が済んだか
@Data
@AllArgsConstructor
public class GradingResultViewModel {
    private boolean finished;
    private int correctCount;
    private int testcaseCount;
}
