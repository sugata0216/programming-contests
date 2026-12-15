package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.GradingResultDto;
import com.example.programmingcontests.dto.PendingSubmissionResultDto;
import com.example.programmingcontests.dto.UngradedTestcaseDto;
import com.example.programmingcontests.entity.SubmissionResult;
import com.example.programmingcontests.exception.GradingResultNotFoundException;
import com.example.programmingcontests.exception.Judge0UnavailableException;
import com.example.programmingcontests.repository.SubmissionResultRepository;
import com.example.programmingcontests.util.Judge0Client;
import com.example.programmingcontests.util.Judge0MemoryLimits;
import com.example.programmingcontests.util.Judge0Result;
import com.example.programmingcontests.util.Judge0Testcase;
import com.example.programmingcontests.viewmodel.GradingResultViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AnswerGradingServiceTest {
    private SubmissionResultRepository submissionResultRepository;
    private Judge0Client judge0Client;
    private AnswerGradingService answerGradingService;

    @BeforeEach
    void setUp() {
        submissionResultRepository = mock(SubmissionResultRepository.class);
        judge0Client = mock(Judge0Client.class);
        answerGradingService = new AnswerGradingService(submissionResultRepository, judge0Client,
                new Judge0MemoryLimits(128000, 512000, 256000));
    }

    private UngradedTestcaseDto ungraded(int usersQuestionId, int testcaseId, String languageName, String sourceCode) {
        UngradedTestcaseDto testcase = new UngradedTestcaseDto();
        testcase.setUsersQuestionId(usersQuestionId);
        testcase.setTestcaseId(testcaseId);
        testcase.setLanguageName(languageName);
        testcase.setJudge0LanguageId(71);
        testcase.setSourceCode(sourceCode);
        testcase.setStdin("in" + testcaseId);
        testcase.setExpectedOutput("out" + testcaseId);
        return testcase;
    }

    private Judge0UnavailableException unavailable() {
        return new Judge0UnavailableException("Judge0 を呼べませんでした", new RuntimeException("503"));
    }

    @SuppressWarnings("unchecked")
    private List<SubmissionResult> insertedResults() {
        ArgumentCaptor<List<SubmissionResult>> captor = ArgumentCaptor.forClass(List.class);
        verify(submissionResultRepository).insertSubmissionResults(captor.capture());
        return captor.getValue();
    }

    // 結果待ちの1件（id は 5）に、Judge0 から result が返ったことにして受け取る
    private void receive(Judge0Result result, boolean retryExpired) {
        PendingSubmissionResultDto pending = new PendingSubmissionResultDto();
        pending.setId(5);
        pending.setJudge0Token("t1");
        pending.setRetryExpired(retryExpired);
        when(submissionResultRepository.selectPendingResults(10, 100)).thenReturn(List.of(pending));
        when(judge0Client.getBatch(List.of("t1"))).thenReturn(List.of(result));
        answerGradingService.receiveResults();
    }

    private Judge0Result judge0Result(int statusId, String stdout) {
        return new Judge0Result("t1", statusId, "0.01", stdout, "compile", "err");
    }

    private SubmissionResult savedResult() {
        ArgumentCaptor<SubmissionResult> captor = ArgumentCaptor.forClass(SubmissionResult.class);
        verify(submissionResultRepository).updateJudgedResult(captor.capture());
        return captor.getValue();
    }

    @Test
    void 解答ごとに送りトークンをテストケースの順に保存する() {
        when(submissionResultRepository.countPendingResults()).thenReturn(59);
        when(submissionResultRepository.selectUngradedTestcases(20)).thenReturn(List.of(
                ungraded(1, 11, "Java", "code"), ungraded(1, 12, "Java", "code")));
        when(judge0Client.submitBatch(71, 512000, "code",
                List.of(new Judge0Testcase("in11", "out11"), new Judge0Testcase("in12", "out12"))))
                .thenReturn(List.of("t1", "t2"));

        answerGradingService.sendUngradedTestcases();

        List<SubmissionResult> results = insertedResults();
        assertEquals(List.of("t1", "t2"), results.stream().map(SubmissionResult::getJudge0Token).toList());
        assertEquals(List.of(11, 12), results.stream().map(SubmissionResult::getTestcaseId).toList());
        assertTrue(results.stream().allMatch(r -> r.getUsersQuestionId() == 1 && r.getStatusId() == 1));
    }

    @Test
    void 結果待ちが60件あれば送らない() {
        when(submissionResultRepository.countPendingResults()).thenReturn(60);

        answerGradingService.sendUngradedTestcases();

        verify(submissionResultRepository, never()).selectUngradedTestcases(anyInt());
        verifyNoInteractions(judge0Client);
    }

    @Test
    void ある解答を送れなくても次の解答は送る() {
        when(submissionResultRepository.selectUngradedTestcases(20)).thenReturn(List.of(
                ungraded(1, 11, "Python", "first"), ungraded(2, 11, "Python", "second")));
        when(judge0Client.submitBatch(anyInt(), anyInt(), eq("first"), anyList())).thenThrow(unavailable());
        when(judge0Client.submitBatch(anyInt(), anyInt(), eq("second"), anyList())).thenReturn(List.of("t2"));

        answerGradingService.sendUngradedTestcases();

        assertEquals(List.of(2), insertedResults().stream().map(SubmissionResult::getUsersQuestionId).toList());
    }

    @Test
    void 結果待ちがなければJudge0に問い合わせない() {
        when(submissionResultRepository.selectPendingResults(10, 100)).thenReturn(List.of());

        answerGradingService.receiveResults();

        verifyNoInteractions(judge0Client);
        // 前の回で判定が済んだ解答が残っていることがあるので、得点は計算する
        verify(submissionResultRepository).updateScores();
    }

    @Test
    void 判定が済んだ結果を保存する() {
        receive(judge0Result(4, "out"), false);

        SubmissionResult saved = savedResult();
        assertEquals(5, saved.getId());
        assertEquals(4, saved.getStatusId());
        assertEquals("out", saved.getStdout());
        assertEquals("err", saved.getStderr());
        assertEquals("compile", saved.getCompileOutput());
    }

    @Test
    void 判定を保存したあとに得点を計算する() {
        receive(judge0Result(3, "out"), false);

        InOrder order = inOrder(submissionResultRepository);
        order.verify(submissionResultRepository).updateJudgedResult(any());
        order.verify(submissionResultRepository).updateScores();
    }

    @Test
    void 順番待ちと実行中は何もしない() {
        receive(judge0Result(1, null), true);
        receive(judge0Result(2, null), true);

        verify(submissionResultRepository, never()).updateJudgedResult(any());
        verify(submissionResultRepository, never()).deletePendingResult(anyInt());
    }

    @Test
    void 判定が止まっていたら行を消して送り直す() {
        PendingSubmissionResultDto pending = new PendingSubmissionResultDto();
        pending.setId(5);
        pending.setJudge0Token("t1");
        pending.setRetryExpired(true);
        pending.setStalled(true);
        when(submissionResultRepository.selectPendingResults(10, 100)).thenReturn(List.of(pending));
        when(judge0Client.getBatch(List.of("t1"))).thenReturn(List.of(judge0Result(2, null)));

        answerGradingService.receiveResults();

        verify(submissionResultRepository).deletePendingResult(5);
        verify(submissionResultRepository, never()).updateJudgedResult(any());
    }

    @Test
    void Judge0の都合で実行できなければ行を消して送り直す() {
        receive(judge0Result(13, null), false);

        verify(submissionResultRepository).deletePendingResult(5);
        verify(submissionResultRepository, never()).updateJudgedResult(any());
    }

    @Test
    void 送り直す期間を過ぎたら13で確定する() {
        // 0 は、Judge0 にトークンがないとき
        receive(new Judge0Result("t1", 0, null, null, null, null), true);

        SubmissionResult saved = savedResult();
        assertEquals(13, saved.getStatusId());
        assertNull(saved.getStdout());
        verify(submissionResultRepository, never()).deletePendingResult(anyInt());
    }

    @Test
    void 結果を受け取れなければ判定は変えずに得点の計算だけをする() {
        PendingSubmissionResultDto pending = new PendingSubmissionResultDto();
        pending.setJudge0Token("t1");
        when(submissionResultRepository.selectPendingResults(10, 100)).thenReturn(List.of(pending));
        when(judge0Client.getBatch(anyList())).thenThrow(unavailable());

        answerGradingService.receiveResults();

        verify(submissionResultRepository, never()).updateJudgedResult(any());
        verify(submissionResultRepository, never()).deletePendingResult(anyInt());
        verify(submissionResultRepository).updateScores();
    }

    @Test
    void 出力はNUL文字を除き先頭の65536文字までにする() {
        receive(judge0Result(3, "a\u0000b" + "😀".repeat(65536)), false);

        assertEquals("ab" + "😀".repeat(65534), savedResult().getStdout());
    }

    @Test
    void 全件の判定が済んで得点が決まったら採点は終わり() {
        GradingResultDto result = new GradingResultDto();
        result.setTestcaseCount(3);
        result.setJudgedCount(2);
        result.setCorrectCount(1);
        when(submissionResultRepository.selectGradingResult("spring", 3, 7)).thenReturn(result);

        assertFalse(answerGradingService.getGradingResult("spring", 3, 7).isFinished());
        result.setJudgedCount(3);
        assertFalse(answerGradingService.getGradingResult("spring", 3, 7).isFinished());
        result.setScore(new BigDecimal("33.0"));
        assertEquals(new GradingResultViewModel(true, 1, 3, new BigDecimal("33.0")),
                answerGradingService.getGradingResult("spring", 3, 7));
    }

    @Test
    void 提出していなければ採点結果は見つからない() {
        GradingResultNotFoundException e = assertThrows(GradingResultNotFoundException.class,
                () -> answerGradingService.getGradingResult("spring", 3, 7));
        assertEquals("採点結果が見つかりません", e.getMessage());
    }
}
