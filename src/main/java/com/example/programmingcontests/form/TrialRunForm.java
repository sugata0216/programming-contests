package com.example.programmingcontests.form;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

// 試し実行の入力（JSON）。languageId は languages.id
@Data
public class TrialRunForm {
    private Integer languageId;
    private String sourceCode;
    private List<TrialRunTestcaseForm> testcases = new ArrayList<>();
}
