package com.example.programmingcontests.viewmodel;

import lombok.AllArgsConstructor;
import lombok.Data;

// 解答を提出したあとのポップアップに出す、提出済みの問題数と出題数
@Data
@AllArgsConstructor
public class QuestionSubmissionViewModel {
    private int submittedCount;
    private int questionCount;
}
