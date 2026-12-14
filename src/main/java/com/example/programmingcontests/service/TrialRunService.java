package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.exception.InvalidTrialRunInputException;
import com.example.programmingcontests.form.TrialRunForm;
import com.example.programmingcontests.form.TrialRunTestcaseForm;
import com.example.programmingcontests.repository.LanguageRepository;
import com.example.programmingcontests.util.Judge0Client;
import com.example.programmingcontests.util.Judge0Result;
import com.example.programmingcontests.util.Judge0Testcase;
import com.example.programmingcontests.viewmodel.TrialRunResultViewModel;
import com.example.programmingcontests.viewmodel.TrialRunResultsViewModel;
import com.example.programmingcontests.viewmodel.TrialRunTokensViewModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

// 問題の登録・編集の画面の試し実行。結果は DB に保存しない
@Service
public class TrialRunService {
    private static final int SOURCE_CODE_MAX_LENGTH = 65536;
    private static final int TESTCASE_MAX_COUNT = 100;
    private static final int TOKEN_MAX_COUNT = 100;
    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

    private final LanguageRepository languageRepository;
    private final Judge0Client judge0Client;
    private final int defaultMemoryLimit;
    private final int javaMemoryLimit;
    private final int javascriptMemoryLimit;

    public TrialRunService(LanguageRepository languageRepository, Judge0Client judge0Client,
                           @Value("${judge0.memory-limit.default}") int defaultMemoryLimit,
                           @Value("${judge0.memory-limit.java}") int javaMemoryLimit,
                           @Value("${judge0.memory-limit.javascript}") int javascriptMemoryLimit) {
        this.languageRepository = languageRepository;
        this.judge0Client = judge0Client;
        this.defaultMemoryLimit = defaultMemoryLimit;
        this.javaMemoryLimit = javaMemoryLimit;
        this.javascriptMemoryLimit = javascriptMemoryLimit;
    }

    // 入力を確かめて Judge0 に送り、トークンをテストケースの順に返す
    public TrialRunTokensViewModel submit(TrialRunForm form) {
        Language language = form.getLanguageId() == null ? null : languageRepository.getLanguageById(form.getLanguageId());
        if (language == null) {
            throw new InvalidTrialRunInputException("言語を選んでください");
        }
        String sourceCode = form.getSourceCode();
        if (sourceCode == null || sourceCode.isBlank()) {
            throw new InvalidTrialRunInputException("模範解答のコードを入力してください");
        }
        if (sourceCode.codePointCount(0, sourceCode.length()) > SOURCE_CODE_MAX_LENGTH) {
            throw new InvalidTrialRunInputException("模範解答のコードは65536文字以内にしてください");
        }
        List<TrialRunTestcaseForm> testcases = form.getTestcases() == null ? List.of() : form.getTestcases();
        if (testcases.isEmpty()) {
            throw new InvalidTrialRunInputException("テストケースを1件以上入力してください");
        }
        if (testcases.size() > TESTCASE_MAX_COUNT) {
            throw new InvalidTrialRunInputException("テストケースは100件までにしてください");
        }

        List<Judge0Testcase> judge0Testcases = new ArrayList<>();
        for (TrialRunTestcaseForm testcase : testcases) {
            // 空の入力を受ける問題もあるので、未入力は空文字として送る
            judge0Testcases.add(new Judge0Testcase(orEmpty(testcase.getStdin()), orEmpty(testcase.getExpectedOutput())));
        }
        return new TrialRunTokensViewModel(judge0Client.submitBatch(
                language.getJudge0LanguageId(), memoryLimit(language), sourceCode, judge0Testcases));
    }

    // トークンの結果を、画面に出す値に詰め替えてトークンの順に返す
    public TrialRunResultsViewModel getResults(List<String> tokens) {
        if (tokens == null || tokens.isEmpty() || tokens.size() > TOKEN_MAX_COUNT) {
            throw new InvalidTrialRunInputException("結果を取得できませんでした");
        }
        for (String token : tokens) {
            if (!TOKEN_PATTERN.matcher(token).matches()) {
                throw new InvalidTrialRunInputException("結果を取得できませんでした");
            }
        }
        List<TrialRunResultViewModel> results = new ArrayList<>();
        for (Judge0Result result : judge0Client.getBatch(tokens)) {
            results.add(toViewModel(result));
        }
        return new TrialRunResultsViewModel(results);
    }

    // Java と JavaScript は default の上限では起動できないので、大きい値を使う
    private int memoryLimit(Language language) {
        return switch (language.getName()) {
            case "Java" -> javaMemoryLimit;
            case "JavaScript" -> javascriptMemoryLimit;
            default -> defaultMemoryLimit;
        };
    }

    // Judge0 の status.id: 1 順番待ち、2 実行中、3 正解、4 不正解、5 時間切れ、6 コンパイルエラー、
    // 7〜12 実行時エラー、13・14 Judge0 の内部のエラー。0（Judge0 に結果がない）も実行できなかったものとして扱う
    private TrialRunResultViewModel toViewModel(Judge0Result result) {
        TrialRunResultViewModel viewModel = new TrialRunResultViewModel();
        int id = result.statusId();
        if (id == 1) {
            set(viewModel, "QUEUED", "順番待ち", false);
        } else if (id == 2) {
            set(viewModel, "RUNNING", "実行中", false);
        } else if (id == 3) {
            set(viewModel, "ACCEPTED", "正解", true);
        } else if (id == 4) {
            set(viewModel, "WRONG_ANSWER", "不正解", true);
        } else if (id == 5) {
            set(viewModel, "TIME_LIMIT_EXCEEDED", "時間切れ", true);
        } else if (id == 6) {
            set(viewModel, "COMPILE_ERROR", "コンパイルエラー", true);
            viewModel.setMessage(result.compileOutput());
        } else if (id >= 7 && id <= 12) {
            set(viewModel, "RUNTIME_ERROR", "実行時エラー", true);
            viewModel.setMessage(result.stderr());
        } else {
            set(viewModel, "INTERNAL_ERROR", "実行できませんでした", true);
        }
        viewModel.setTime(result.time());
        viewModel.setStdout(result.stdout());
        return viewModel;
    }

    private void set(TrialRunResultViewModel viewModel, String status, String label, boolean finished) {
        viewModel.setStatus(status);
        viewModel.setStatusLabel(label);
        viewModel.setFinished(finished);
    }

    private String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
