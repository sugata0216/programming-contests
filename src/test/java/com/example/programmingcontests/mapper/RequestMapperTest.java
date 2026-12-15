package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.QuestionRequestHistoryDto;
import com.example.programmingcontests.dto.ReviewResultDto;
import com.example.programmingcontests.entity.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.OffsetDateTime;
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
        // data.sql のサンプルデータが子のテーブルから参照しているので、参照している行ごと空にする。
        // TRUNCATE もテストの終わりにロールバックされる
        jdbcTemplate.update("TRUNCATE request_questions, requests, question_list, questions, users, difficulty CASCADE");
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

    private int insertRequestAt(String description, String createdAt) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO requests (description, created_at) VALUES (?, ?::timestamptz) RETURNING id",
                Integer.class, description, createdAt);
    }

    @Test
    void 問題の履歴を新しいリクエストから順に取得する() {
        // 登録した順（id の順）と日時の順を変えて、日時で並ぶことを確かめる。日時が同じなら id の大きい順
        int newest = insertRequestAt("3回目", "2026-12-03 10:00:00+09");
        int oldest = insertRequestAt("1回目", "2026-12-01 10:00:00+09");
        int sameTime = insertRequestAt("3回目と同時", "2026-12-03 10:00:00+09");
        for (int requestId : List.of(newest, oldest, sameTime)) {
            requestMapper.insertRequestQuestion(requestId, questionId);
        }

        List<QuestionRequestHistoryDto> history = requestMapper.getRequestHistory(questionId);

        assertEquals(List.of("3回目と同時", "3回目", "1回目"),
                history.stream().map(QuestionRequestHistoryDto::getDescription).toList());
    }

    @Test
    void 送信済みの履歴には判断と送信した管理者が入る() {
        int requestId = insertRequestAt("確認お願いします", "2026-12-01 10:00:00+09");
        requestMapper.insertRequestQuestion(requestId, questionId);
        setStatus(requestId, questionId, "not_approved", "直してください");
        requestMapper.updateRequestReviewed(requestId, userId);

        List<QuestionRequestHistoryDto> history = requestMapper.getRequestHistory(questionId);

        assertEquals(1, history.size());
        assertEquals(requestId, history.get(0).getRequestId());
        assertEquals(OffsetDateTime.parse("2026-12-01T10:00:00+09:00").toInstant(),
                history.get(0).getRequestedAt().toInstant());
        assertEquals("not_approved", history.get(0).getQuestionStatus());
        assertEquals("直してください", history.get(0).getReviewReason());
        assertEquals("owner", history.get(0).getReviewerName());
        assertNotNull(history.get(0).getReviewedAt());
    }

    @Test
    void 未送信の履歴は送信した管理者と送信日時がnull() {
        requestMapper.insertRequestQuestion(insertRequest().getId(), questionId);

        List<QuestionRequestHistoryDto> history = requestMapper.getRequestHistory(questionId);

        assertEquals(1, history.size());
        assertEquals("not_reviewed", history.get(0).getQuestionStatus());
        assertNull(history.get(0).getReviewerName());
        assertNull(history.get(0).getReviewedAt());
    }

    @Test
    void 履歴にほかの問題の判断は混ざらない() {
        int q2 = insertQuestion("q2");
        int q3 = insertQuestion("q3");
        Request request = insertRequest();
        requestMapper.insertRequestQuestion(request.getId(), questionId);
        requestMapper.insertRequestQuestion(request.getId(), q2);
        setStatus(request.getId(), q2, "not_approved", "q2 の理由");

        List<QuestionRequestHistoryDto> history = requestMapper.getRequestHistory(questionId);

        assertEquals(1, history.size());
        assertNull(history.get(0).getReviewReason());
        assertTrue(requestMapper.getRequestHistory(q3).isEmpty());
    }
}
