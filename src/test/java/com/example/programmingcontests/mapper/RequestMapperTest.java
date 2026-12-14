package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.ReviewResultDto;
import com.example.programmingcontests.entity.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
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
    private int difficultyId;
    private int userId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM request_questions");
        jdbcTemplate.update("DELETE FROM requests");
        jdbcTemplate.update("DELETE FROM question_list");
        jdbcTemplate.update("DELETE FROM questions");
        jdbcTemplate.update("DELETE FROM users");
        jdbcTemplate.update("DELETE FROM difficulty");
        difficultyId = jdbcTemplate.queryForObject(
                "INSERT INTO difficulty (name, estimated_duration) VALUES ('easy', 10) RETURNING id", Integer.class);
        userId = jdbcTemplate.queryForObject(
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

    @Test
    void リクエストをロックして読むと全カラムが入る() {
        Request inserted = insertRequest();

        Request request = requestMapper.getRequestByIdForUpdate(inserted.getId());

        assertEquals(inserted.getId(), request.getId());
        assertEquals("確認お願いします", request.getDescription());
        assertNotNull(request.getCreatedAt());
        assertNull(request.getReviewedUserId());
        assertNull(request.getReviewedAt());
    }

    @Test
    void 存在しないリクエストを読むとnull() {
        assertNull(requestMapper.getRequestByIdForUpdate(-1));
    }

    @Test
    void 判断を保存すると状態と理由が入る() {
        Request request = insertRequest();
        requestMapper.insertRequestQuestion(request.getId(), questionId);

        int updated = requestMapper.updateRequestQuestionReview(request.getId(), questionId, "not_approved", "直してください");

        assertEquals(1, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM request_questions");
        assertEquals("not_approved", row.get("question_status"));
        assertEquals("直してください", row.get("review_reason"));
    }

    @Test
    void 理由をnullで保存すると理由が消える() {
        Request request = insertRequest();
        requestMapper.insertRequestQuestion(request.getId(), questionId);
        requestMapper.updateRequestQuestionReview(request.getId(), questionId, "not_approved", "直してください");

        int updated = requestMapper.updateRequestQuestionReview(request.getId(), questionId, "approved", null);

        assertEquals(1, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM request_questions");
        assertEquals("approved", row.get("question_status"));
        assertNull(row.get("review_reason"));
    }

    @Test
    void リクエストに含まれない問題は更新されない() {
        Request request = insertRequest();
        requestMapper.insertRequestQuestion(request.getId(), questionId);

        int updated = requestMapper.updateRequestQuestionReview(request.getId(), questionId + 1, "approved", null);

        assertEquals(0, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM request_questions");
        assertEquals("not_reviewed", row.get("question_status"));
    }

    @Test
    void 送信済みのリクエストは更新されない() {
        Request request = insertRequest();
        requestMapper.insertRequestQuestion(request.getId(), questionId);
        jdbcTemplate.update("UPDATE requests SET reviewed_at = current_timestamp WHERE id = ?", request.getId());

        int updated = requestMapper.updateRequestQuestionReview(request.getId(), questionId, "approved", null);

        assertEquals(0, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM request_questions");
        assertEquals("not_reviewed", row.get("question_status"));
        assertNull(row.get("review_reason"));
    }

    private int insertQuestion(String name) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output, created_user_id)"
                        + " VALUES (?, ?, 's', 'i', 'o', ?) RETURNING id",
                Integer.class, name, difficultyId, userId);
    }

    private void setStatus(int requestId, int questionId, String status, String reason) {
        jdbcTemplate.update("UPDATE request_questions SET question_status = ?, review_reason = ? WHERE request_id = ? AND question_id = ?",
                status, reason, requestId, questionId);
    }

    @Test
    void 未判断の問題を数える() {
        Request request = insertRequest();
        int q2 = insertQuestion("q2");
        int q3 = insertQuestion("q3");
        requestMapper.insertRequestQuestion(request.getId(), questionId);
        requestMapper.insertRequestQuestion(request.getId(), q2);
        requestMapper.insertRequestQuestion(request.getId(), q3);
        setStatus(request.getId(), q2, "pending", null);
        setStatus(request.getId(), q3, "approved", null);

        // 判断し終えたリクエスト（MyBatis は同じ SELECT の結果をキャッシュするので、更新して数え直さず別のリクエストで確かめる）
        Request reviewed = insertRequest();
        requestMapper.insertRequestQuestion(reviewed.getId(), questionId);
        requestMapper.insertRequestQuestion(reviewed.getId(), q2);
        setStatus(reviewed.getId(), questionId, "not_approved", "直してください");
        setStatus(reviewed.getId(), q2, "approved", null);

        assertEquals(2, requestMapper.countUnreviewedRequestQuestions(request.getId()));
        assertEquals(0, requestMapper.countUnreviewedRequestQuestions(reviewed.getId()));
    }

    @Test
    void 送信済みにすると日時と送信者が入る() {
        Request request = insertRequest();

        int updated = requestMapper.updateRequestReviewed(request.getId(), userId);

        assertEquals(1, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM requests WHERE id = ?", request.getId());
        assertNotNull(row.get("reviewed_at"));
        assertEquals(userId, row.get("reviewed_user_id"));
    }

    @Test
    void 送信済みのリクエストは送信済みに更新されない() {
        Request request = insertRequest();
        requestMapper.updateRequestReviewed(request.getId(), userId);

        assertEquals(0, requestMapper.updateRequestReviewed(request.getId(), userId));
    }

    @Test
    void 判断の結果を問題の順に取得する() {
        Request request = insertRequest();
        int q2 = insertQuestion("q2");
        requestMapper.insertRequestQuestion(request.getId(), q2);
        requestMapper.insertRequestQuestion(request.getId(), questionId);
        setStatus(request.getId(), q2, "approved", null);
        setStatus(request.getId(), questionId, "not_approved", "直してください");

        List<ReviewResultDto> results = requestMapper.getReviewResults(request.getId());

        assertEquals(2, results.size());
        assertEquals("q2", results.get(0).getQuestionName());
        assertEquals("approved", results.get(0).getQuestionStatus());
        assertNull(results.get(0).getReviewReason());
        assertEquals("owner@example.com", results.get(0).getCreatorMail());
        assertEquals("q", results.get(1).getQuestionName());
        assertEquals("not_approved", results.get(1).getQuestionStatus());
        assertEquals("直してください", results.get(1).getReviewReason());
        assertEquals("owner@example.com", results.get(1).getCreatorMail());
    }
}
