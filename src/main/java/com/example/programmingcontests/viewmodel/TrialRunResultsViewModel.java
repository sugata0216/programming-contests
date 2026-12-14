package com.example.programmingcontests.viewmodel;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

// 試し実行の結果の一覧（トークンの順）
@Data
@AllArgsConstructor
public class TrialRunResultsViewModel {
    private List<TrialRunResultViewModel> results;
}
