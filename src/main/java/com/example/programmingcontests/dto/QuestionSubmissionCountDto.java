package com.example.programmingcontests.dto;

import lombok.Data;

// 大会の出題数と、そのうち利用者が提出した問題の数
@Data
public class QuestionSubmissionCountDto {
    private int submittedCount;
    private int questionCount;
}
