package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.RankingDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる。
// 同じトランザクションの中では current_timestamp が変わらないので、時刻の境目をちょうどで確かめられる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RankingMapperTest {
    @Autowired
    private RankingMapper rankingMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int languageId;
    private int aliceId;
    private int bobId;
    private int firstQuestionId;
    private int secondQuestionId;
    private int tournamentId;

    // 制限時間 60 分、更新停止は終了の 10 分前の大会を、30 分前に始めた状態にする。問題は2問、参加者は2人
    @BeforeEach
    void setUp() {
        // 全部の大会を更新する SQL なので、ほかの大会の順位表と提出をなくす
        jdbcTemplate.execute("TRUNCATE rankings, users_questions, entry_users CASCADE");
        languageId = id("SELECT MIN(id) FROM languages");
        aliceId = insertUser("ranking-alice@example.com", "alice");
        bobId = insertUser("ranking-bob@example.com", "bob");
        firstQuestionId = insertQuestion("順位テスト1");
        secondQuestionId = insertQuestion("順位テスト2");
        tournamentId = insertTournament("ranking-test-2099");
    }

    private int id(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Integer.class, args);
    }

    private int insertUser(String mail, String name) {
        return id("INSERT INTO users (mail, name, password) VALUES (?, ?, 'x') RETURNING id", mail, name);
    }

    // テストケースは2件
    private int insertQuestion(String name) {
        int questionId = id("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id)"
                + " VALUES (?, (SELECT MIN(id) FROM difficulty), 's', 'i', 'o', false, true, ?) RETURNING id", name, aliceId);
        jdbcTemplate.update("INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)"
                + " VALUES (?, '1', '1', true, 1), (?, '2', '2', false, 2)", questionId, questionId);
        return questionId;
    }

    private int insertTournament(String url) {
        int id = id("INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, status, url, is_published)"
                + " VALUES ('順位テスト', current_timestamp - interval '30 minutes', '概要', 60, 10, 'ongoing', ?, true)"
                + " RETURNING id", url);
        jdbcTemplate.update("INSERT INTO question_list (tournament_id, question_id, question_order) VALUES (?, ?, 1), (?, ?, 2)",
                id, firstQuestionId, id, secondQuestionId);
        jdbcTemplate.update("INSERT INTO entry_users (user_id, tournament_id) VALUES (?, ?), (?, ?)", aliceId, id, bobId, id);
        return id;
    }

    // 提出して採点が済んだ解答を作る。statusIds はテストケースの順の判定で、judgedMinutesAgo 分前に判定が済んだことにする
    private void insertGradedAnswer(int tournament, int userId, int questionId, double score, int judgedMinutesAgo, int... statusIds) {
        int usersQuestionId = id("INSERT INTO users_questions (user_id, question_id, tournament_id, answer, language_id, score, submitted_at)"
                + " VALUES (?, ?, ?, 'code', ?, ?, current_timestamp - interval '30 minutes') RETURNING id",
                userId, questionId, tournament, languageId, score);
        for (int i = 0; i < statusIds.length; i++) {
            jdbcTemplate.update("INSERT INTO submission_results (users_question_id, testcase_id, status_id, judged_at)"
                    + " SELECT ?, id, ?, current_timestamp - make_interval(mins => ?) FROM testcases"
                    + " WHERE question_id = ? AND display_order = ?",
                    usersQuestionId, statusIds[i], judgedMinutesAgo, questionId, i + 1);
        }
    }

    private void updateTournament(String set) {
        jdbcTemplate.update("UPDATE tournaments SET " + set + " WHERE id = ?", tournamentId);
    }

    // 「名前:得点:正解した問題の数」を名前の順に並べる
    private List<String> rankings(int tournament) {
        return jdbcTemplate.queryForList("SELECT u.name || ':' || trim_scale(r.score) || ':' || r.number_of_questions"
                + " FROM rankings r JOIN users u ON u.id = r.user_id WHERE r.tournament_id = ? ORDER BY u.name",
                String.class, tournament);
    }

    // 「順位:名前:得点」を返す
    private List<String> frozenRankings() {
        return rankingMapper.selectFrozenRankings(tournamentId).stream()
                .map((RankingDto r) -> r.getRank() + ":" + r.getUserName() + ":"
                        + r.getScore().stripTrailingZeros().toPlainString()).toList();
    }

    @Test
    void 提出した問題の得点と正解した問題の数をまとめる() {
        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 90, 20, 3, 3);
        insertGradedAnswer(tournamentId, aliceId, secondQuestionId, 49.5, 20, 3, 4);
        // 開いただけの問題は、得点が入っていても数えない
        jdbcTemplate.update("INSERT INTO users_questions (user_id, question_id, tournament_id, score) VALUES (?, ?, ?, 99)",
                bobId, firstQuestionId, tournamentId);

        assertEquals(2, rankingMapper.updateRankings());

        assertEquals(List.of("alice:139.5:1", "bob:0:0"), rankings(tournamentId));
    }

    @Test
    void 判定が残っている問題は正解した問題に数えない() {
        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 0, 20, 3);

        rankingMapper.updateRankings();

        assertEquals(List.of("alice:0:0", "bob:0:0"), rankings(tournamentId));
    }

    @Test
    void ほかの大会の得点は混ぜない() {
        int otherTournamentId = insertTournament("ranking-other-2099");
        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 90, 20, 3, 3);
        insertGradedAnswer(otherTournamentId, bobId, firstQuestionId, 70, 20, 3, 3);

        assertEquals(4, rankingMapper.updateRankings());

        assertEquals(List.of("alice:90:1", "bob:0:0"), rankings(tournamentId));
        assertEquals(List.of("alice:0:0", "bob:70:1"), rankings(otherTournamentId));
    }

    @Test
    void 二回目は値が変わった行だけを書き換える() {
        rankingMapper.updateRankings();
        assertEquals(0, rankingMapper.updateRankings());

        insertGradedAnswer(tournamentId, bobId, firstQuestionId, 50, 1, 3, 4);

        assertEquals(1, rankingMapper.updateRankings());
        assertEquals(List.of("alice:0:0", "bob:50:0"), rankings(tournamentId));
        assertEquals(1, id("SELECT COUNT(*) FROM rankings WHERE updated_at IS NOT NULL"));
    }

    @Test
    void 更新停止の時刻ちょうどから計算し直さない() {
        rankingMapper.updateRankings();
        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 90, 0, 3, 3);

        updateTournament("date = current_timestamp - interval '50 minutes'");
        assertEquals(0, rankingMapper.updateRankings());

        updateTournament("date = current_timestamp - interval '49 minutes'");
        assertEquals(1, rankingMapper.updateRankings());
    }

    @Test
    void 更新停止を設定していなければ終了まで計算し直す() {
        updateTournament("date = current_timestamp - interval '59 minutes', stop_remaining_time = NULL");

        assertEquals(2, rankingMapper.updateRankings());
    }

    @Test
    void 終了した大会は結果を公開するまで計算し直す() {
        updateTournament("date = current_timestamp - interval '60 minutes', status = 'after'");
        assertEquals(2, rankingMapper.updateRankings());

        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 90, 0, 3, 3);
        assertEquals(1, rankingMapper.updateRankings());

        // 1行でも公開済みなら、大会の全員の結果を変えない
        jdbcTemplate.update("UPDATE rankings SET is_published = true WHERE tournament_id = ? AND user_id = ?", tournamentId, aliceId);
        insertGradedAnswer(tournamentId, bobId, firstQuestionId, 70, 0, 3, 3);
        assertEquals(0, rankingMapper.updateRankings());
        assertEquals(List.of("alice:90:1", "bob:0:0"), rankings(tournamentId));
    }

    @Test
    void 公開するとその大会の全行だけを公開済みにする() {
        int otherTournamentId = insertTournament("ranking-other-2099");
        rankingMapper.updateRankings();
        assertFalse(rankingMapper.existsPublishedRanking(tournamentId));

        assertEquals(2, rankingMapper.publishRankings(tournamentId));

        assertTrue(rankingMapper.existsPublishedRanking(tournamentId));
        assertFalse(rankingMapper.existsPublishedRanking(otherTournamentId));
        assertEquals(0, rankingMapper.publishRankings(tournamentId));
    }

    @Test
    void 得点がない提出済みの解答だけを採点中とみなす() {
        int otherTournamentId = insertTournament("ranking-other-2099");
        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 0, 20, 4, 4);
        // 開いただけの問題は数えない
        jdbcTemplate.update("INSERT INTO users_questions (user_id, question_id, tournament_id) VALUES (?, ?, ?)",
                bobId, firstQuestionId, tournamentId);
        insertGradedAnswer(otherTournamentId, aliceId, firstQuestionId, 0, 20, 3);
        jdbcTemplate.update("UPDATE users_questions SET score = NULL WHERE tournament_id = ?", otherTournamentId);

        assertFalse(rankingMapper.existsUnscoredAnswer(tournamentId));
        assertTrue(rankingMapper.existsUnscoredAnswer(otherTournamentId));
    }

    @Test
    void 開催前と削除済みの大会は計算しない() {
        updateTournament("status = 'before'");
        assertEquals(0, rankingMapper.updateRankings());

        updateTournament("status = 'ongoing', is_deleted = true");
        assertEquals(0, rankingMapper.updateRankings());
    }

    @Test
    void 停止時点の順位表には停止までに判定が済んだ解答だけを入れる() {
        // 60 分前に始まり、10 分前に更新を止めて、いま終了した大会
        updateTournament("date = current_timestamp - interval '60 minutes', status = 'after'");
        insertGradedAnswer(tournamentId, aliceId, firstQuestionId, 60.5, 10, 3, 3);
        insertGradedAnswer(tournamentId, aliceId, secondQuestionId, 20, 9, 3, 3);
        insertGradedAnswer(tournamentId, bobId, firstQuestionId, 70, 9, 3, 3);
        // 2件目のテストケースの判定が残っている
        insertGradedAnswer(tournamentId, bobId, secondQuestionId, 30, 20, 3);

        rankingMapper.updateRankings();

        assertEquals(List.of("alice:80.5:2", "bob:100:1"), rankings(tournamentId));
        assertEquals(List.of("1:alice:60.5", "2:bob:0"), frozenRankings());
    }

    @Test
    void 停止時点の順位表の同点は同じ順位にして次を飛ばす() {
        int carolId = insertUser("ranking-carol@example.com", "carol");
        jdbcTemplate.update("INSERT INTO entry_users (user_id, tournament_id) VALUES (?, ?)", carolId, tournamentId);
        insertGradedAnswer(tournamentId, carolId, firstQuestionId, 50, 25, 3, 3);
        insertGradedAnswer(tournamentId, bobId, firstQuestionId, 50, 25, 3, 3);

        assertEquals(List.of("1:bob:50", "1:carol:50", "3:alice:0"), frozenRankings());
    }

    @Test
    void 更新停止を設定していなければ停止時点の順位表は空() {
        updateTournament("stop_remaining_time = NULL");

        assertTrue(frozenRankings().isEmpty());
    }
}
