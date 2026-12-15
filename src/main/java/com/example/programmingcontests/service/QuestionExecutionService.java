package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionExecutionTestCaseDto;
import com.example.programmingcontests.form.QuestionRunForm;
import com.example.programmingcontests.form.TrialRunForm;
import com.example.programmingcontests.form.TrialRunTestcaseForm;
import com.example.programmingcontests.repository.QuestionSolveRepository;
import com.example.programmingcontests.viewmodel.QuestionSolveViewModel;
import com.example.programmingcontests.viewmodel.TrialRunResultsViewModel;
import com.example.programmingcontests.viewmodel.TrialRunTokensViewModel;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class QuestionExecutionService {
    private final QuestionSolveService questionSolveService;
    private final QuestionSolveRepository questionSolveRepository;
    private final TrialRunService trialRunService;

    public QuestionExecutionService(
            QuestionSolveService questionSolveService,
            QuestionSolveRepository questionSolveRepository,
            TrialRunService trialRunService) {
        this.questionSolveService = questionSolveService;
        this.questionSolveRepository = questionSolveRepository;
        this.trialRunService = trialRunService;
    }

    public TrialRunTokensViewModel submit(
            String url, int questionId, int userId, QuestionRunForm form) {
        QuestionSolveViewModel page = requireAccessiblePage(url, questionId, userId);

        if (form.getSourceCode() == null || form.getSourceCode().isBlank()) {
            throw new IllegalArgumentException("コードを入力してください。");
        }
        if (form.getLanguageId() == null) {
            throw new IllegalArgumentException("プログラミング言語を選択してください。");
        }
        if (page.getLanguages().stream()
                .noneMatch(language -> language.getId() == form.getLanguageId())) {
            throw new IllegalArgumentException("この大会では選択した言語を使用できません。");
        }

        List<QuestionExecutionTestCaseDto> cases =
                questionSolveRepository.selectAllTestCases(questionId);
        if (cases.isEmpty()) {
            throw new IllegalStateException("この問題にはテストケースがありません。");
        }

        // Judge0への送信には既存の管理者側Serviceを使い、
        // テストケースはDBから取得したものだけを渡す。
        TrialRunForm trialForm = new TrialRunForm();
        trialForm.setLanguageId(form.getLanguageId());
        trialForm.setSourceCode(form.getSourceCode());

        List<TrialRunTestcaseForm> trialCases = new ArrayList<>();
        for (QuestionExecutionTestCaseDto testCase : cases) {
            TrialRunTestcaseForm trialCase = new TrialRunTestcaseForm();
            trialCase.setStdin(testCase.getStdin());
            trialCase.setExpectedOutput(testCase.getExpectedOutput());
            trialCases.add(trialCase);
        }
        trialForm.setTestcases(trialCases);

        return trialRunService.submit(trialForm);
    }

    public TrialRunResultsViewModel getResults(
            String url, int questionId, int userId, List<String> tokens) {
        requireAccessiblePage(url, questionId, userId);
        return trialRunService.getResults(tokens);
    }

    private QuestionSolveViewModel requireAccessiblePage(
            String url, int questionId, int userId) {
        QuestionSolveViewModel page =
                questionSolveService.getQuestionDetail(url, questionId, userId);

        if (page == null) {
            throw new IllegalArgumentException("この問題を実行できません。");
        }
        if (page.isSubmitted()) {
            throw new IllegalStateException("提出済みの問題は再実行できません。");
        }
        return page;
    }
}