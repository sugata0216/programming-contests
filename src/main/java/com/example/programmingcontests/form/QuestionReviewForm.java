package com.example.programmingcontests.form;

import lombok.Data;

// 問題ごとの判断（許可または拒否）
@Data
public class QuestionReviewForm {
    private String decision; // approved（許可）または not_approved（拒否）
    private String reason; // 拒否の理由。許可のときは入力しない
}
