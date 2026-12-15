package com.example.programmingcontests.dto;

import lombok.Data;

// 提出された解答と、まだ Judge0 に送っていないテストケース1件
@Data
public class UngradedTestcaseDto {
    private int usersQuestionId;
    private int testcaseId;
    private String sourceCode;
    private String languageName;
    private int judge0LanguageId;
    private String stdin;
    private String expectedOutput;
}
