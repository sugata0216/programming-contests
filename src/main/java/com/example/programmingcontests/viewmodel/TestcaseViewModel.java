package com.example.programmingcontests.viewmodel;

import lombok.Data;

@Data
public class TestcaseViewModel {
    /** 標準入力。なければ null */
    private String stdin;
    private String expectedOutput;
    /** 問題文に入力例・出力例として載せるなら true */
    private boolean isSample;
}
