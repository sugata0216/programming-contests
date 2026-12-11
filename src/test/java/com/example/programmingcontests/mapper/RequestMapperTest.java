package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RequestMapperTest {
    @Autowired
    private RequestMapper requestMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int questionId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM request_questions");
        jdbcTemplate.update("DELETE FROM requests");
        jdbcTemplate.update("DELETE FROM question_list");
        jdbcTemplate.update("DELETE FROM questions");
        jdbcTemplate.update("DELETE FROM users");
        jdbcTemplate.update("DELETE FROM difficulty");
        int difficultyId = jdbcTemplate.queryForObject(
                "INSERT INTO difficulty (name, estimated_duration) VALUES ('easy', 10) RETURNING id", Integer.class);
        int userId = jdbcTemplate.queryForObject(
                "INSERT INTO users (mail, name, password, is_organizer) VALUES ('owner@example.com', 'owner', 'x', true) RETURNING id",
                Integer.class);
        questionId = jdbcTemplate.queryForObject(
                "INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output, created_user_id)"
                        + " VALUES ('q', ?, 's', 'i', 'o', ?) RETURNING id",
                Integer.class, difficultyId, userId);
    }

    private Request insertRequest() {
        Request request = new Request();
        request.setDescription("確認お願いします");
        requestMapper.insertRequest(request);
        return request;
    }

    @Test
    void リクエストを登録すると採番されたidが入り未送信になる() {
        Request request = insertRequest();

        assertTrue(request.getId() > 0);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM requests WHERE id = ?", request.getId());
        assertEquals("確認お願いします", row.get("description"));
        assertNotNull(row.get("created_at"));
        assertNull(row.get("reviewed_user_id"));
        assertNull(row.get("reviewed_at"));
    }

    @Test
    void リクエストに問題を追加すると未審査になる() {
        Request request = insertRequest();

        requestMapper.insertRequestQuestion(request.getId(), questionId);

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM request_questions");
        assertEquals(request.getId(), row.get("request_id"));
        assertEquals(questionId, row.get("question_id"));
        assertEquals("not_reviewed", row.get("question_status"));
        assertNull(row.get("review_reason"));
    }
}
