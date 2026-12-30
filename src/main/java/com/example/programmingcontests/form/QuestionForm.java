package com.example.programmingcontests.form;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionForm {
    private String name;
    // 管理用の名称（任意）
    private String managementName;
    // 難易度の id
    private Integer difficulty;
    private String notes;
    private String statement;
    private String explanationInput;
    private String explanationOutput;
    private List<SectionForm> sections = new ArrayList<>();
    private List<TestcaseForm> testcases = new ArrayList<>();
    private List<ModelAnswerForm> modelAnswers = new ArrayList<>();
    private List<MultipartFile> images = new ArrayList<>();
}
