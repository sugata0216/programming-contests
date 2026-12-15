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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 提出された解答を、問題の全テストケースで採点する。提出の処理からは呼ばず、決まった間隔で自動で実行する。
 * 採点していないものを DB から探すので、途中でアプリや Judge0 が止まっても、動き出せば続きから採点する。
 */
@Service
public class AnswerGradingService {
    // Judge0 は待ち行列が100件を超えると受け付けないので、結果待ちを60件未満、1回に送るのを20件までにする
    private static final int PENDING_MAX_COUNT = 60;
    private static final int SEND_MAX_COUNT = 20;
    private static final int RECEIVE_MAX_COUNT = 100;
    // Judge0 の都合で実行できなかったときに送り直す期間（提出からの分数）。送ってからこの分数がたっても判定されないときも送り直す
    private static final int RETRY_MINUTES = 10;
    private static final int OUTPUT_MAX_LENGTH = 65536;
    // Judge0 の status.id。3以上は判定が済んでいる
    private static final int STATUS_IN_QUEUE = 1;
    private static final int STATUS_PROCESSING = 2;
    private static final int STATUS_INTERNAL_ERROR = 13;

    private static final Logger log = LoggerFactory.getLogger(AnswerGradingService.class);

    private final SubmissionResultRepository submissionResultRepository;
    private final Judge0Client judge0Client;
    private final Judge0MemoryLimits judge0MemoryLimits;

    public AnswerGradingService(SubmissionResultRepository submissionResultRepository, Judge0Client judge0Client,
                                Judge0MemoryLimits judge0MemoryLimits) {
        this.submissionResultRepository = submissionResultRepository;
        this.judge0Client = judge0Client;
        this.judge0MemoryLimits = judge0MemoryLimits;
    }

    // 採点していないテストケースを、提出の早い順に Judge0 へ送る
    @Scheduled(cron = "${answer-grading.cron}")
    public void sendUngradedTestcases() {
        if (submissionResultRepository.countPendingResults() >= PENDING_MAX_COUNT) {
            return;
        }
        Map<Integer, List<UngradedTestcaseDto>> testcasesByAnswer = new LinkedHashMap<>();
        for (UngradedTestcaseDto testcase : submissionResultRepository.selectUngradedTestcases(SEND_MAX_COUNT)) {
            testcasesByAnswer.computeIfAbsent(testcase.getUsersQuestionId(), id -> new ArrayList<>()).add(testcase);
        }
        testcasesByAnswer.forEach((usersQuestionId, testcases) -> {
            try {
                send(testcases);
            } catch (Judge0UnavailableException e) {
                // 結果の行を入れていないので、次の回で送り直す
                log.warn("解答を採点に送れませんでした: usersQuestionId={}, {}", usersQuestionId, e.getCause().getMessage());
            }
        });
    }

    private void send(List<UngradedTestcaseDto> testcases) {
        UngradedTestcaseDto answer = testcases.get(0);
        List<Judge0Testcase> judge0Testcases = testcases.stream()
                .map(testcase -> new Judge0Testcase(testcase.getStdin(), testcase.getExpectedOutput())).toList();
        List<String> tokens = judge0Client.submitBatch(answer.getJudge0LanguageId(),
                judge0MemoryLimits.limitFor(answer.getLanguageName()), answer.getSourceCode(), judge0Testcases);

        List<SubmissionResult> results = new ArrayList<>();
        for (int i = 0; i < testcases.size(); i++) {
            SubmissionResult result = new SubmissionResult();
            result.setUsersQuestionId(testcases.get(i).getUsersQuestionId());
            result.setTestcaseId(testcases.get(i).getTestcaseId());
            result.setJudge0Token(tokens.get(i));
            result.setStatusId(STATUS_IN_QUEUE);
            results.add(result);
        }
        submissionResultRepository.insertSubmissionResults(results);
    }

    // 送ったテストケースの判定を受け取って保存し、全件の判定が済んだ解答の得点を計算する。
    // Judge0 から受け取れなくても、判定が済んでいる解答の得点は計算する。
    // どれも独立した更新で、Judge0 の応答を待つ間に DB の接続をふさがないように、@Transactional は付けない
    @Scheduled(cron = "${answer-grading.cron}")
    public void receiveResults() {
        receivePendingResults();
        submissionResultRepository.updateScores();
    }

    private void receivePendingResults() {
        List<PendingSubmissionResultDto> pendingResults =
                submissionResultRepository.selectPendingResults(RETRY_MINUTES, RECEIVE_MAX_COUNT);
        if (pendingResults.isEmpty()) {
            return;
        }
        List<Judge0Result> judge0Results;
        try {
            judge0Results = judge0Client.getBatch(
                    pendingResults.stream().map(PendingSubmissionResultDto::getJudge0Token).toList());
        } catch (Judge0UnavailableException e) {
            log.warn("採点の結果を受け取れませんでした: {}", e.getCause().getMessage());
            return;
        }
        for (int i = 0; i < pendingResults.size(); i++) {
            receive(pendingResults.get(i), judge0Results.get(i));
        }
    }

    private void receive(PendingSubmissionResultDto pending, Judge0Result judge0Result) {
        int statusId = judge0Result.statusId();
        if (statusId == STATUS_IN_QUEUE || statusId == STATUS_PROCESSING) {
            if (pending.isStalled()) {
                // 実行中に Judge0 のワーカーが落ちると、判定が済まないままになる。行を消して送り直す
                submissionResultRepository.deletePendingResult(pending.getId());
            }
            return;
        }
        // 0 は、Judge0 にトークンがない（Judge0 のデータが消えたなど）
        boolean failedByJudge0 = statusId == 0 || statusId == STATUS_INTERNAL_ERROR;
        if (failedByJudge0 && !pending.isRetryExpired()) {
            // 行を消すと、次の回で送り直す
            submissionResultRepository.deletePendingResult(pending.getId());
            return;
        }
        SubmissionResult result = new SubmissionResult();
        result.setId(pending.getId());
        result.setStatusId(failedByJudge0 ? STATUS_INTERNAL_ERROR : statusId);
        result.setStdout(toSavable(judge0Result.stdout()));
        result.setStderr(toSavable(judge0Result.stderr()));
        result.setCompileOutput(toSavable(judge0Result.compileOutput()));
        submissionResultRepository.updateJudgedResult(result);
    }

    // PostgreSQL の text に入らない NUL 文字を除き、長い出力は先頭だけにする。正誤は Judge0 が全文で判定している
    private String toSavable(String output) {
        if (output == null) {
            return null;
        }
        String text = output.replace("\u0000", "");
        if (text.codePointCount(0, text.length()) <= OUTPUT_MAX_LENGTH) {
            return text;
        }
        // 絵文字などの途中で切らないように、コードポイントで数える
        return text.substring(0, text.offsetByCodePoints(0, OUTPUT_MAX_LENGTH));
    }

    // 自分が提出した解答の採点結果を返す。テストケースの中身が分からないように、数と得点だけを返す
    public GradingResultViewModel getGradingResult(String url, int questionId, int userId) {
        GradingResultDto result = submissionResultRepository.selectGradingResult(url, questionId, userId);
        if (result == null) {
            throw new GradingResultNotFoundException("採点結果が見つかりません");
        }
        boolean finished = result.getJudgedCount() == result.getTestcaseCount() && result.getScore() != null;
        return new GradingResultViewModel(finished, result.getCorrectCount(), result.getTestcaseCount(), result.getScore());
    }
}
