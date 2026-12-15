package com.example.programmingcontests.entity;

import lombok.Data;

// 提出した解答を、テストケース1件で実行した結果
@Data
public class SubmissionResult {
    private int id;
    private int usersQuestionId;
    private int testcaseId;
    private String judge0Token;
    // Judge0 の status.id（1〜14）
    private Integer statusId;
    private String stdout;
    private String stderr;
    private String compileOutput;
}
