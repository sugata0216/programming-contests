package com.example.programmingcontests.form;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

// チェックリクエストの送信
@Data
public class QuestionRequestForm {
    private List<Integer> questionIds = new ArrayList<>();
    private String description;
}
