package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.exception.InvalidTrialRunInputException;
import com.example.programmingcontests.form.TrialRunForm;
import com.example.programmingcontests.form.TrialRunTestcaseForm;
import com.example.programmingcontests.repository.LanguageRepository;
import com.example.programmingcontests.util.Judge0Client;
import com.example.programmingcontests.util.Judge0MemoryLimits;
import com.example.programmingcontests.util.Judge0Result;
import com.example.programmingcontests.util.Judge0Testcase;
import com.example.programmingcontests.viewmodel.TrialRunResultViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrialRunServiceTest {
    private static final String TOKEN_MESSAGE = "結果を取得できませんでした";

    private LanguageRepository languageRepository;
    private Judge0Client judge0Client;
    private TrialRunService trialRunService;

    @BeforeEach
    void setUp() {
        languageRepository = mock(LanguageRepository.class);
        judge0Client = mock(Judge0Client.class);
        trialRunService = new TrialRunService(languageRepository, judge0Client,
                new Judge0MemoryLimits(128000, 512000, 256000));
        when(languageRepository.getLanguageById(1)).thenReturn(language(1, "Java", 62));
        when(languageRepository.getLanguageById(2)).thenReturn(language(2, "Python", 71));
        when(languageRepository.getLanguageById(3)).thenReturn(language(3, "JavaScript", 63));
        when(judge0Client.submitBatch(anyInt(), anyInt(), anyString(), anyList())).thenReturn(List.of("t1"));
    }

    private Language language(int id, String name, int judge0LanguageId) {
        Language language = new Language();
        language.setId(id);
        language.setName(name);
        language.setJudge0LanguageId(judge0LanguageId);
        return language;
    }

    private TrialRunTestcaseForm testcase(String stdin, String expectedOutput) {
        TrialRunTestcaseForm testcase = new TrialRunTestcaseForm();
        testcase.setStdin(stdin);
        testcase.setExpectedOutput(expectedOutput);
        return testcase;
    }

    private TrialRunForm form(Integer languageId, String sourceCode, int testcaseCount) {
        TrialRunForm form = new TrialRunForm();
        form.setLanguageId(languageId);
        form.setSourceCode(sourceCode);
        List<TrialRunTestcaseForm> testcases = new ArrayList<>();
        for (int i = 0; i < testcaseCount; i++) {
            testcases.add(testcase("1", "2"));
        }
        form.setTestcases(testcases);
        return form;
    }

    private void assertInvalid(TrialRunForm form, String message) {
        InvalidTrialRunInputException e = assertThrows(InvalidTrialRunInputException.class,
                () -> trialRunService.submit(form));
        assertEquals(message, e.getMessage());
        verify(judge0Client, never()).submitBatch(anyInt(), anyInt(), anyString(), anyList());
    }

    @Test
    void 言語とコードとテストケースをJudge0に送りトークンを返す() {
        assertEquals(List.of("t1"), trialRunService.submit(form(1, "class Main {}", 1)).getTokens());

        verify(judge0Client).submitBatch(62, 512000, "class Main {}", List.of(new Judge0Testcase("1", "2")));
    }

    @Test
    void JavaScriptはjavascriptのメモリの上限でほかはdefault() {
        trialRunService.submit(form(3, "console.log(1)", 1));
        trialRunService.submit(form(2, "print(1)", 1));

        verify(judge0Client).submitBatch(63, 256000, "console.log(1)", List.of(new Judge0Testcase("1", "2")));
        verify(judge0Client).submitBatch(71, 128000, "print(1)", List.of(new Judge0Testcase("1", "2")));
    }

    @Test
    void 言語が未選択かないならエラー() {
        assertInvalid(form(null, "print(1)", 1), "言語を選んでください");
        assertInvalid(form(99, "print(1)", 1), "言語を選んでください");
    }

    @Test
    void コードが空白だけならエラー() {
        assertInvalid(form(2, null, 1), "模範解答のコードを入力してください");
        assertInvalid(form(2, " \n", 1), "模範解答のコードを入力してください");
    }

    @Test
    void コードは65536文字まで() {
        assertInvalid(form(2, "a".repeat(65537), 1), "模範解答のコードは65536文字以内にしてください");

        trialRunService.submit(form(2, "a".repeat(65536), 1));
        verify(judge0Client).submitBatch(anyInt(), anyInt(), anyString(), anyList());
    }

    @Test
    void テストケースは1件から100件まで() {
        assertInvalid(form(2, "print(1)", 0), "テストケースを1件以上入力してください");
        assertInvalid(form(2, "print(1)", 101), "テストケースは100件までにしてください");

        trialRunService.submit(form(2, "print(1)", 100));
        verify(judge0Client).submitBatch(anyInt(), anyInt(), anyString(), anyList());
    }

    @Test
    void テストケースの入力と期待出力が空でも送る() {
        TrialRunForm form = form(2, "print(1)", 0);
        form.setTestcases(List.of(testcase(null, null)));

        trialRunService.submit(form);

        verify(judge0Client).submitBatch(71, 128000, "print(1)", List.of(new Judge0Testcase("", "")));
    }

    // 状態 statusId の結果1件を詰め替えて返す
    private TrialRunResultViewModel resultOf(int statusId) {
        String token = UUID.randomUUID().toString();
        when(judge0Client.getBatch(List.of(token)))
                .thenReturn(List.of(new Judge0Result(token, statusId, "0.02", "out", "compile", "stderr")));
        return trialRunService.getResults(List.of(token)).getResults().get(0);
    }

    private void assertStatus(int statusId, String status, String label, boolean finished) {
        TrialRunResultViewModel result = resultOf(statusId);
        assertEquals(status, result.getStatus());
        assertEquals(label, result.getStatusLabel());
        assertEquals(finished, result.isFinished());
    }

    @Test
    void 状態を画面用の値に詰め替える() {
        assertStatus(1, "QUEUED", "順番待ち", false);
        assertStatus(2, "RUNNING", "実行中", false);
        assertStatus(3, "ACCEPTED", "正解", true);
        assertStatus(4, "WRONG_ANSWER", "不正解", true);
        assertStatus(5, "TIME_LIMIT_EXCEEDED", "時間切れ", true);
        assertStatus(6, "COMPILE_ERROR", "コンパイルエラー", true);
        for (int id = 7; id <= 12; id++) {
            assertStatus(id, "RUNTIME_ERROR", "実行時エラー", true);
        }
        assertStatus(13, "INTERNAL_ERROR", "実行できませんでした", true);
        assertStatus(14, "INTERNAL_ERROR", "実行できませんでした", true);
        // Judge0 に結果がなかったとき（Judge0Client が 0 にする）
        assertStatus(0, "INTERNAL_ERROR", "実行できませんでした", true);
    }

    @Test
    void 時間と実際の出力を返す() {
        TrialRunResultViewModel result = resultOf(4);

        assertEquals("0.02", result.getTime());
        assertEquals("out", result.getStdout());
    }

    @Test
    void コンパイルエラーはcompile_outputを実行時エラーはstderrをmessageにする() {
        assertEquals("compile", resultOf(6).getMessage());
        assertEquals("stderr", resultOf(11).getMessage());
        assertNull(resultOf(3).getMessage());
        assertNull(resultOf(4).getMessage());
    }

    private TrialRunResultViewModel resultOf(int statusId, String stdout, String stderr) {
        String token = UUID.randomUUID().toString();
        when(judge0Client.getBatch(List.of(token)))
                .thenReturn(List.of(new Judge0Result(token, statusId, "0.02", stdout, null, stderr)));
        return trialRunService.getResults(List.of(token)).getResults().get(0);
    }

    private void assertMemoryLimitExceeded(int statusId, String stdout, String stderr) {
        TrialRunResultViewModel result = resultOf(statusId, stdout, stderr);
        assertEquals("MEMORY_LIMIT_EXCEEDED", result.getStatus());
        assertEquals("メモリ超過", result.getStatusLabel());
        assertTrue(result.isFinished());
        assertEquals(stdout, result.getStdout());
    }

    // 出力は、Judge0 1.13.1 で各言語のコードにメモリを使いすぎさせて得たもの
    @Test
    void メモリの上限を超えたときのエラーが出ていればメモリ超過にする() {
        assertMemoryLimitExceeded(11, null, "Traceback (most recent call last):\n"
                + "  File \"script.py\", line 2, in <module>\nMemoryError\n");
        assertMemoryLimitExceeded(11, null, "terminate called after throwing an instance of 'std::bad_alloc'\n"
                + "  what():  std::bad_alloc\n");
        assertMemoryLimitExceeded(11, null, "Unhandled Exception:\nSystem.OutOfMemoryException: "
                + "Insufficient memory to continue the execution of the program.\n");
        String java = "Exception in thread \"main\" java.lang.OutOfMemoryError: Java heap space\n";
        assertMemoryLimitExceeded(11, null, java);
        // Java は、少しずつ使うと時間切れになる
        assertMemoryLimitExceeded(5, null, java);
        String javaScript = "FATAL ERROR: CALL_AND_RETRY_LAST Allocation failed - JavaScript heap out of memory\n";
        assertMemoryLimitExceeded(11, null, javaScript);
        assertMemoryLimitExceeded(5, null, javaScript);
        assertMemoryLimitExceeded(11, null, "RangeError: Array buffer allocation failed\n");
        // PHP は標準出力に出す
        assertMemoryLimitExceeded(11, "\nFatal error: Out of memory (allocated 62111744)", "mmap() failed");
        assertMemoryLimitExceeded(11, "\nFatal error: Allowed memory size of 134217728 bytes exhausted", null);
    }

    @Test
    void メモリ超過のmessageは説明の下に標準エラー出力を付ける() {
        assertEquals("メモリの上限を超えたため、実行を止めました。\nMemoryError",
                resultOf(11, null, "MemoryError").getMessage());
        assertEquals("メモリの上限を超えたため、実行を止めました。",
                resultOf(11, "Fatal error: Out of memory", null).getMessage());
    }

    @Test
    void メモリと関係ないエラーはそのままにする() {
        assertEquals("RUNTIME_ERROR", resultOf(11, null, "ZeroDivisionError: division by zero").getStatus());
        assertEquals("RUNTIME_ERROR", resultOf(11, null, "Segmentation fault      (core dumped) ./a.out").getStatus());
        assertEquals("RUNTIME_ERROR", resultOf(11, null, null).getStatus());
        assertEquals("TIME_LIMIT_EXCEEDED", resultOf(5, null, null).getStatus());
        // PHP の文言は、標準出力にあるときだけ見る
        assertEquals("RUNTIME_ERROR", resultOf(11, "MemoryError", null).getStatus());
    }

    @Test
    void 正解と不正解とコンパイルエラーは同じ文字を出力しても変わらない() {
        assertEquals("ACCEPTED", resultOf(3, "Fatal error: Out of memory", "MemoryError").getStatus());
        assertEquals("WRONG_ANSWER", resultOf(4, "Fatal error: Out of memory", "MemoryError").getStatus());
        assertEquals("COMPILE_ERROR", resultOf(6, "Fatal error: Out of memory", "MemoryError").getStatus());
    }

    private void assertInvalidTokens(List<String> tokens) {
        InvalidTrialRunInputException e = assertThrows(InvalidTrialRunInputException.class,
                () -> trialRunService.getResults(tokens));
        assertEquals(TOKEN_MESSAGE, e.getMessage());
    }

    @Test
    void トークンが0件か101件以上かUUIDの形でなければエラー() {
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            many.add(UUID.randomUUID().toString());
        }

        assertInvalidTokens(List.of());
        assertInvalidTokens(null);
        assertInvalidTokens(many);
        assertInvalidTokens(List.of("not-a-token"));
        assertInvalidTokens(List.of("1-1-1-1-1"));
        verify(judge0Client, never()).getBatch(any());
    }

    @Test
    void トークンは100件まで問い合わせる() {
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            tokens.add(UUID.randomUUID().toString());
        }
        when(judge0Client.getBatch(tokens)).thenReturn(List.of());

        assertTrue(trialRunService.getResults(tokens).getResults().isEmpty());
        assertFalse(tokens.isEmpty());
    }
}
