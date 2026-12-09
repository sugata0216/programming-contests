package com.example.programmingcontests.viewmodel;

import lombok.Data;

// 大会作成画面の、出題する問題のプルダウンの選択肢
@Data
public class QuestionViewModel {
    private int id;
    // 例: 二分探索 (やさしい)
    private String label;
}
