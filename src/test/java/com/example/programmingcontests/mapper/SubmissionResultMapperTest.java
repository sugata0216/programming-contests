package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.GradingResultDto;
import com.example.programmingcontests.dto.PendingSubmissionResultDto;
import com.example.programmingcontests.dto.UngradedTestcaseDto;
import com.example.programmingcontests.entity.SubmissionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class SubmissionResultMapperTest {
    private static final String URL = "grading-test-2099";

    @Autowired
    private SubmissionResultMapper submissionResultMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;
    private int otherUserId;
    private int questionId;
    private int tournamentId;
    private int firstTestcaseId;
    private int secondTestcaseId;

    // テストケースが2件の問題を1問出題し、2人がエントリーした大会を作る
    @BeforeEach
    void setUp() {
        // 全体から読む SELECT を確かめるので、ほかの提出をなくす
        jdbcTemplate.execute("TRUNCATE users_questions CASCADE");
        userId = insertUser("grading-user@example.com");
        otherUserId = insertUser("grading-other@example.com");
        questionId = id("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id)"
                + " VALUES ('採点テスト', (SELECT MIN(id) FROM difficulty), 's', 'i', 'o', false, true, ?) RETURNING id", userId);
        // 表示順と登録順を逆にして、表示順に読むことを確かめる
        secondTestcaseId = insertTestcase("2", 2);
        firstTestcaseId = insertTestcase("1", 1);
        tournamentId = id("INSERT INTO tournaments (name, date, description, time_limit, status, url, is_published)"
                + " VALUES ('採点テスト', current_timestamp, '概要', 60, 'ongoing', ?, true) RETURNING id", URL);
        jdbcTemplate.update("INSERT INTO question_list (tournament_id, question_id, question_order) VALUES (?, ?, 1)",
                tournamentId, questionId);
        for (int user : new int[]{userId, otherUserId}) {
            jdbcTemplate.update("INSERT INTO entry_users (user_id, tournament_id) VALUES (?, ?)", user, tournamentId);
        }
    }

    private int id(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Integer.class, args);
    }

    private int insertUser(String mail) {
        return id("INSERT INTO users (mail, name, password) VALUES (?, '採点', 'x') RETURNING id", mail);
    }

    private int insertTestcase(String stdin, int displayOrder) {
        return id("INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)"
                + " VALUES (?, ?, 'out', false, ?) RETURNING id", questionId, stdin, displayOrder);
    }

    // minutesAgo 分前に提出した解答を作る。null なら、問題を開いただけで未提出
    private int insertAnswer(int user, Integer minutesAgo) {
        return id("INSERT INTO users_questions (user_id, question_id, tournament_id, answer, language_id, submitted_at)"
                + " VALUES (?, ?, ?, 'code', (SELECT id FROM languages WHERE name = 'Python'),"
                + " current_timestamp - make_interval(mins => ?::integer)) RETURNING id", user, questionId, tournamentId, minutesAgo);
    }

    private SubmissionResult result(int usersQuestionId, int testcaseId, String token) {
        SubmissionResult result = new SubmissionResult();
        result.setUsersQuestionId(usersQuestionId);
        result.setTestcaseId(testcaseId);
        result.setJudge0Token(token);
        result.setStatusId(1);
        return result;
    }

    private void judge(int id, int statusId) {
        SubmissionResult result = new SubmissionResult();
        result.setId(id);
        result.setStatusId(statusId);
        result.setStdout("out");
        result.setStderr("err");
        result.setCompileOutput("compile");
        submissionResultMapper.updateJudgedResult(result);
    }

    @Test
    void 提出済みの解答のテストケースを提出の早い順と表示順に読む() {
        int later = insertAnswer(userId, 1);
        int earlier = insertAnswer(otherUserId, 2);

        List<UngradedTestcaseDto> found = submissionResultMapper.selectUngradedTestcases(3);

        assertEquals(List.of(earlier, earlier, later), found.stream().map(UngradedTestcaseDto::getUsersQuestionId).toList());
        assertEquals(List.of(firstTestcaseId, secondTestcaseId, firstTestcaseId),
                found.stream().map(UngradedTestcaseDto::getTestcaseId).toList());
        UngradedTestcaseDto first = found.get(0);
        assertEquals("code", first.getSourceCode());
        assertEquals("Python", first.getLanguageName());
        assertEquals(id("SELECT judge0_language_id FROM languages WHERE name = 'Python'"), first.getJudge0LanguageId());
        assertEquals("1", first.getStdin());
        assertEquals("out", first.getExpectedOutput());
    }

    @Test
    void 未提出の解答と結果の行があるテストケースは読まない() {
        int submitted = insertAnswer(userId, 1);
        insertAnswer(otherUserId, null);
        submissionResultMapper.insertSubmissionResults(List.of(result(submitted, firstTestcaseId, "t1")));

        List<UngradedTestcaseDto> found = submissionResultMapper.selectUngradedTestcases(20);

        assertEquals(List.of(secondTestcaseId), found.stream().map(UngradedTestcaseDto::getTestcaseId).toList());
    }

    @Test
    void 同じテストケースの行は二重に入れない() {
        int submitted = insertAnswer(userId, 1);
        submissionResultMapper.insertSubmissionResults(List.of(result(submitted, firstTestcaseId, "t1")));

        submissionResultMapper.insertSubmissionResults(List.of(
                result(submitted, firstTestcaseId, "t2"), result(submitted, secondTestcaseId, "t3")));

        assertEquals(List.of("t1", "t3"), submissionResultMapper.selectPendingResults(10, 100).stream()
                .map(PendingSubmissionResultDto::getJudge0Token).toList());
    }

    @Test
    void 判定すると結果を保存し結果待ちから外す() {
        int submitted = insertAnswer(userId, 1);
        submissionResultMapper.insertSubmissionResults(List.of(
                result(submitted, firstTestcaseId, "t1"), result(submitted, secondTestcaseId, "t2")));
        int firstId = submissionResultMapper.selectPendingResults(10, 100).get(0).getId();

        judge(firstId, 4);
        // 判定が済んだ行は、上書きも削除もしない
        judge(firstId, 3);
        submissionResultMapper.deletePendingResult(firstId);

        assertEquals(1, submissionResultMapper.countPendingResults());
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM submission_results WHERE id = ?", firstId);
        assertEquals(4, row.get("status_id"));
        assertEquals("out", row.get("stdout"));
        assertEquals("err", row.get("stderr"));
        assertEquals("compile", row.get("compile_output"));
        assertNotNull(row.get("judged_at"));
    }

    @Test
    void 結果待ちの行を消すとまた未採点になる() {
        int submitted = insertAnswer(userId, 1);
        submissionResultMapper.insertSubmissionResults(List.of(result(submitted, firstTestcaseId, "t1")));

        submissionResultMapper.deletePendingResult(submissionResultMapper.selectPendingResults(10, 100).get(0).getId());

        assertEquals(0, submissionResultMapper.countPendingResults());
        assertEquals(2, submissionResultMapper.selectUngradedTestcases(20).size());
    }

    @Test
    void 提出から決まった分数がたつと送り直しの期間を過ぎる() {
        submissionResultMapper.insertSubmissionResults(List.of(
                result(insertAnswer(userId, 9), firstTestcaseId, "t1"),
                result(insertAnswer(otherUserId, 10), firstTestcaseId, "t2")));

        assertEquals(List.of(false, true), submissionResultMapper.selectPendingResults(10, 100).stream()
                .map(PendingSubmissionResultDto::isRetryExpired).toList());
        assertEquals(1, submissionResultMapper.selectPendingResults(10, 1).size());
    }

    @Test
    void 送ってから決まった分数がたつと判定が止まったとみなす() {
        // 提出は20分前でも、送ったばかりなら止まったとみなさない
        int submitted = insertAnswer(userId, 20);
        submissionResultMapper.insertSubmissionResults(List.of(
                result(submitted, firstTestcaseId, "t1"), result(submitted, secondTestcaseId, "t2")));
        jdbcTemplate.update("UPDATE submission_results SET created_at = current_timestamp - interval '10 minutes'"
                + " WHERE judge0_token = 't2'");

        assertEquals(List.of(false, true), submissionResultMapper.selectPendingResults(10, 100).stream()
                .map(PendingSubmissionResultDto::isStalled).toList());
    }

    @Test
    void 自分の解答の判定済みと正解の数を数える() {
        int mine = insertAnswer(userId, 1);
        int other = insertAnswer(otherUserId, 1);
        submissionResultMapper.insertSubmissionResults(List.of(result(mine, firstTestcaseId, "t1"),
                result(other, firstTestcaseId, "t2"), result(other, secondTestcaseId, "t3")));
        List<PendingSubmissionResultDto> pending = submissionResultMapper.selectPendingResults(10, 100);
        judge(pending.get(1).getId(), 3);
        judge(pending.get(2).getId(), 4);

        GradingResultDto myResult = submissionResultMapper.selectGradingResult(URL, questionId, userId);
        assertEquals(2, myResult.getTestcaseCount());
        assertEquals(0, myResult.getJudgedCount());
        assertEquals(0, myResult.getCorrectCount());
        GradingResultDto otherResult = submissionResultMapper.selectGradingResult(URL, questionId, otherUserId);
        assertEquals(2, otherResult.getJudgedCount());
        assertEquals(1, otherResult.getCorrectCount());
        assertNull(otherResult.getScore());
    }

    @Test
    void 計算した得点を採点結果に含める() {
        insertJudgedAnswer(userId, 62, 3, 4);
        submissionResultMapper.updateScores();

        assertEquals(new BigDecimal("49.5"), submissionResultMapper.selectGradingResult(URL, questionId, userId).getScore());
    }

    // 開いてから seconds 秒後に提出し、2件のテストケースが statusIds の順に判定された解答を作る
    private int insertJudgedAnswer(int user, int seconds, int... statusIds) {
        int id = insertAnswer(user, 0);
        jdbcTemplate.update("UPDATE users_questions SET opened_at = submitted_at - make_interval(secs => ?) WHERE id = ?", seconds, id);
        int[] testcaseIds = {firstTestcaseId, secondTestcaseId};
        for (int i = 0; i < statusIds.length; i++) {
            jdbcTemplate.update("INSERT INTO submission_results (users_question_id, testcase_id, status_id, judged_at)"
                    + " VALUES (?, ?, ?, current_timestamp)", id, testcaseIds[i], statusIds[i]);
        }
        return id;
    }

    private void setDifficulty(String name) {
        jdbcTemplate.update("UPDATE questions SET difficulty = (SELECT id FROM difficulty WHERE name = ?) WHERE id = ?", name, questionId);
    }

    private BigDecimal score(int usersQuestionId) {
        return jdbcTemplate.queryForObject("SELECT score FROM users_questions WHERE id = ?", BigDecimal.class, usersQuestionId);
    }

    @ParameterizedTest
    @CsvSource({
            // 難易度, 開いてから提出までの秒数, 2件目の判定, 得点
            "初級, 62, 4, 49.5",
            "初級, 29, 3, 100.0",
            "初級, 30, 3, 99.0",
            "初級, 89, 3, 99.0",
            "初級, 90, 3, 98.0",
            "中級, 90, 3, 294.0",
            "上級, 60, 3, 594.0",
            "超級, 60, 3, 990.0",
            // 39分、40分、2時間。40分からは下がらない
            "超級, 2340, 3, 610.0",
            "超級, 2400, 3, 600.0",
            "超級, 7200, 3, 600.0"
    })
    void 配点と時間と正解の割合から得点を計算する(String difficulty, int seconds, int secondStatusId, String expected) {
        setDifficulty(difficulty);
        int id = insertJudgedAnswer(userId, seconds, 3, secondStatusId);

        submissionResultMapper.updateScores();

        assertEquals(new BigDecimal(expected), score(id));
    }

    @Test
    void 得点は小数第2位を四捨五入する() {
        setDifficulty("中級");
        int thirdTestcaseId = insertTestcase("3", 3);
        // 3件のうち1件か2件の正解で割り切れないように、配点を 200 にする
        jdbcTemplate.update("UPDATE difficulty SET points = 200 WHERE name = '中級'");
        int oneCorrect = insertJudgedAnswer(userId, 0, 3, 4);
        int twoCorrect = insertJudgedAnswer(otherUserId, 0, 3, 3);
        for (int id : new int[]{oneCorrect, twoCorrect}) {
            jdbcTemplate.update("INSERT INTO submission_results (users_question_id, testcase_id, status_id, judged_at)"
                    + " VALUES (?, ?, 4, current_timestamp)", id, thirdTestcaseId);
        }

        submissionResultMapper.updateScores();

        // 66.66… と 133.33…
        assertEquals(new BigDecimal("66.7"), score(oneCorrect));
        assertEquals(new BigDecimal("133.3"), score(twoCorrect));
    }

    @Test
    void 一件も正解しなければ0点() {
        int id = insertJudgedAnswer(userId, 300, 4, 6);

        submissionResultMapper.updateScores();

        assertEquals(new BigDecimal("0.0"), score(id));
    }

    @Test
    void 判定が残っている解答と未提出の解答の得点は計算しない() {
        int judging = insertJudgedAnswer(userId, 60, 3);
        submissionResultMapper.insertSubmissionResults(List.of(result(judging, secondTestcaseId, "t1")));
        int opened = insertAnswer(otherUserId, null);

        submissionResultMapper.updateScores();

        assertNull(score(judging));
        assertNull(score(opened));
    }

    @Test
    void 一度入れた得点は変えない() {
        int id = insertJudgedAnswer(userId, 60, 3, 3);
        submissionResultMapper.updateScores();
        jdbcTemplate.update("UPDATE difficulty SET points = 500");

        submissionResultMapper.updateScores();

        assertEquals(new BigDecimal("99.0"), score(id));
    }

    @Test
    void 未提出なら採点結果はない() {
        insertAnswer(userId, null);
        insertAnswer(otherUserId, 1);

        assertNull(submissionResultMapper.selectGradingResult(URL, questionId, userId));
        assertNotNull(submissionResultMapper.selectGradingResult(URL, questionId, otherUserId));
    }

    @Test
    void 公開されていない大会なら採点結果はない() {
        insertAnswer(userId, 1);
        jdbcTemplate.update("UPDATE tournaments SET is_published = false WHERE id = ?", tournamentId);

        assertNull(submissionResultMapper.selectGradingResult(URL, questionId, userId));
    }
}
