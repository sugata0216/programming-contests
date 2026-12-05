package com.example.programmingcontests.entity;

import lombok.Data;

@Data
public class Testcase {
    private int id;
    private int questionId;
    // 標準入力がなければ NULL
    private String stdin;
    private String expectedOutput;
    private boolean isSample;
    private int displayOrder;
}
