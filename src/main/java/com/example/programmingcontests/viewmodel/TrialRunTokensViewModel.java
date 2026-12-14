package com.example.programmingcontests.viewmodel;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

// 試し実行を受け付けたときに返す、Judge0 のトークン（テストケースの順）
@Data
@AllArgsConstructor
public class TrialRunTokensViewModel {
    private List<String> tokens;
}
