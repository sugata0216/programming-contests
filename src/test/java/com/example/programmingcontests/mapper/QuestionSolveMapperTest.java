package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.QuestionSubmissionCountDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuestionSolveMapperTest {
    @Autowired
    private QuestionSolveMapper questionSolveMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;
    private int otherUserId;
    private int questionId;
    private int tournamentId;
    private int languageId;

    // 制限時間 60 分の開催中の大会に2問を出題し、2人が1問目を開いた状態にする
    @BeforeEach
    void setUp() {
        languageId = id("SELECT id FROM languages ORDER BY id LIMIT 1");
        userId = insertUser("submit-user@example.com");
        otherUserId = insertUser("submit-other@example.com");
        questionId = insertQuestion("提出テスト1");
        int secondQuestionId = insertQuestion("提出テスト2");
        tournamentId = id("INSERT INTO tournaments (name, date, description, time_limit, status, url, is_published)"
                + " VALUES ('提出テスト', current_timestamp, '概要', 60, 'ongoing', 'submit-test-2099', true) RETURNING id");
        jdbcTemplate.update("INSERT INTO question_list (tournament_id, question_id, question_order) VALUES (?, ?, 1), (?, ?, 2)",
                tournamentId, questionId, tournamentId, secondQuestionId);
        for (int user : new int[]{userId, otherUserId}) {
            jdbcTemplate.update("INSERT INTO entry_users (user_id, tournament_id) VALUES (?, ?)", user, tournamentId);
            questionSolveMapper.insertUserQuestionIfAbsent(user, questionId, tournamentId);
        }
    }

    private int id(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Integer.class, args);
    }

    private int insertUser(String mail) {
        return id("INSERT INTO users (mail, name, password) VALUES (?, '提出', 'x') RETURNING id", mail);
    }

    private int insertQuestion(String name) {
        return id("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id)"
                + " VALUES (?, (SELECT MIN(id) FROM difficulty), 's', 'i', 'o', false, true, ?) RETURNING id", name, userId);
    }

    private int submit(String answer) {
        return questionSolveMapper.submitAnswer(userId, tournamentId, questionId, languageId, answer);
    }

    private Map<String, Object> row(int user) {
        return jdbcTemplate.queryForMap("SELECT answer, language_id, submitted_at FROM users_questions"
                + " WHERE user_id = ? AND tournament_id = ? AND question_id = ?", user, tournamentId, questionId);
    }

    private void assertNotSubmitted(int user) {
        assertNull(row(user).get("answer"));
        assertNull(row(user).get("submitted_at"));
    }

    @Test
    void 制限時間内なら自分の行にだけ解答を保存する() {
        assertEquals(1, submit("print(1)"));

        assertEquals("print(1)", row(userId).get("answer"));
        assertEquals(languageId, row(userId).get("language_id"));
        assertNotNull(row(userId).get("submitted_at"));
        assertNotSubmitted(otherUserId);
    }

    @Test
    void 利用者の問題の画面には管理用の名称を渡さない() {
        jdbcTemplate.update("UPDATE questions SET management_name = '運営だけの名称' WHERE id = ?", questionId);

        assertFalse(questionSolveMapper.selectQuestionDetail(tournamentId, questionId).toString().contains("運営だけの名称"));
    }

    @Test
    void 開いただけで未提出の行も取得できる() {
        assertNotNull(questionSolveMapper.selectUserAnswer(userId, tournamentId, questionId));
        assertNull(questionSolveMapper.selectUserAnswer(userId, tournamentId, 0));
    }

    @Test
    void 二回目は保存せず最初の解答を残す() {
        submit("first");

        assertEquals(0, submit("second"));
        assertEquals("first", row(userId).get("answer"));
    }

    @Test
    void 制限時間ちょうどからは保存しない() {
        // 同じトランザクションの中では current_timestamp が変わらないので、ちょうど制限時間になる
        jdbcTemplate.update("UPDATE tournaments SET date = current_timestamp - interval '60 minutes' WHERE id = ?", tournamentId);

        assertEquals(0, submit("late"));
        assertNotSubmitted(userId);
    }

    @Test
    void 開催中でない大会には保存しない() {
        for (String status : new String[]{"before", "after"}) {
            jdbcTemplate.update("UPDATE tournaments SET status = ? WHERE id = ?", status, tournamentId);
            assertEquals(0, submit("closed"));
        }
        assertNotSubmitted(userId);
    }

    @Test
    void 出題数と自分の提出済みの数を数える() {
        submit("print(1)");

        QuestionSubmissionCountDto mine = questionSolveMapper.selectSubmissionCount(userId, tournamentId);
        assertEquals(1, mine.getSubmittedCount());
        assertEquals(2, mine.getQuestionCount());
        // 開いただけの問題は、提出済みに数えない
        assertEquals(0, questionSolveMapper.selectSubmissionCount(otherUserId, tournamentId).getSubmittedCount());
    }
}
