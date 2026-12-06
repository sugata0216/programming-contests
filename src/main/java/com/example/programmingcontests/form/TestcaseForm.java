package com.example.programmingcontests.form;

import lombok.Data;

@Data
public class TestcaseForm {
    private String stdin;
    private String expectedOutput;
    private boolean sample;
}
