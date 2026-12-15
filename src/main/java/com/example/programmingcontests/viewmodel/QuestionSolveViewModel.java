package com.example.programmingcontests.viewmodel;

import com.example.programmingcontests.dto.QuestionImageDto;
import com.example.programmingcontests.dto.QuestionSampleTestCaseDto;
import com.example.programmingcontests.dto.QuestionSectionDto;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class QuestionSolveViewModel {
    private String tournamentUrl;
    private int questionId;
    private String questionName;

    private String statement;
    private String explanationInput;
    private String explanationOutput;

    private List<QuestionSectionDto> sections = new ArrayList<>();
    private List<QuestionSampleTestCaseDto> sampleTestCases = new ArrayList<>();

    private List<LanguageOptionViewModel> languages = new ArrayList<>();
    private Integer selectedLanguageId;

    private String answerCode;
    private boolean submitted;
    private String tournamentName;
    private String remainingTimeText;
    private int questionOrder;
    private String difficultyName;
    private List<QuestionImageDto> images;
}