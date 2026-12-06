package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Question;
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
class QuestionMapperTest {
    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int difficultyId;
    private int ownerId;
    private int otherId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM questions");
        jdbcTemplate.update("DELETE FROM users");
        jdbcTemplate.update("DELETE FROM difficulty");
        jdbcTemplate.update("INSERT INTO difficulty (name, estimated_duration) VALUES ('easy', 10)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('owner@example.com', 'owner', 'x', true)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('other@example.com', 'other', 'x', true)");
        difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty", Integer.class);
        ownerId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = 'owner@example.com'", Integer.class);
        otherId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = 'other@example.com'", Integer.class);

        // 名前, is_draft, is_approved, is_deleted, 作成者（この順に id が振られる）
        insert("approved", false, true, false, ownerId);
        insert("approved-other", false, true, false, otherId);
        insert("approved-draft", true, true, false, ownerId); // フラグの組み合わせがおかしいが、承認済みとして扱う
        insert("approved-deleted", false, true, true, ownerId);
        insert("draft-owner", true, false, false, ownerId);
        insert("draft-other", true, false, false, otherId);
        insert("draft-deleted", true, false, true, ownerId);
        insert("requested-owner", false, false, false, ownerId);
        insert("requested-other", false, false, false, otherId);
        insert("requested-deleted", false, false, true, ownerId);
    }

    private void insert(String name, boolean isDraft, boolean isApproved, boolean isDeleted, int createdUserId) {
        jdbcTemplate.update(
                "INSERT INTO questions (name, difficulty, notes, statement, explanation_input, explanation_output, is_draft, is_approved, created_user_id, is_deleted)"
                        + " VALUES (?, ?, 'memo', 's', 'i', 'o', ?, ?, ?, ?)",
                name, difficultyId, isDraft, isApproved, createdUserId, isDeleted);
    }

    private List<String> names(List<Question> questions) {
        return questions.stream().map(Question::getName).toList();
    }

    @Test
    void 承認済みは削除されていない承認済みの問題を作成者を問わずid順で返す() {
        assertEquals(List.of("approved", "approved-other", "approved-draft"), names(questionMapper.getApprovedQuestions()));
    }

    @Test
    void 一覧では各フィールドを取り問題文と説明は取らない() {
        Question question = questionMapper.getApprovedQuestions().get(0);

        assertEquals("approved", question.getName());
        assertEquals(difficultyId, question.getDifficulty());
        assertEquals("memo", question.getNotes());
        assertFalse(question.isDraft());
        assertTrue(question.isApproved());
        assertNotNull(question.getCreatedAt());
        assertEquals(ownerId, question.getCreatedUserId());
        assertNull(question.getUpdatedAt());
        assertNull(question.getUpdatedUserId());
        assertFalse(question.isDeleted());
        assertNull(question.getStatement());
        assertNull(question.getExplanationInput());
        assertNull(question.getExplanationOutput());
    }

    @Test
    void 仮保存は全員分をid順で返し承認済みは含まない() {
        assertEquals(List.of("draft-owner", "draft-other"), names(questionMapper.getDraftQuestions()));
    }

    @Test
    void 仮保存を作成者で絞り込む() {
        assertEquals(List.of("draft-owner"), names(questionMapper.getDraftQuestionsByCreatedUserId(ownerId)));
        assertEquals(List.of("draft-other"), names(questionMapper.getDraftQuestionsByCreatedUserId(otherId)));
    }

    @Test
    void リクエスト済みは全員分をid順で返す() {
        assertEquals(List.of("requested-owner", "requested-other"), names(questionMapper.getRequestedQuestions()));
    }

    @Test
    void リクエスト済みを作成者で絞り込む() {
        assertEquals(List.of("requested-owner"), names(questionMapper.getRequestedQuestionsByCreatedUserId(ownerId)));
        assertEquals(List.of("requested-other"), names(questionMapper.getRequestedQuestionsByCreatedUserId(otherId)));
    }

    @Test
    void いない作成者で絞ると空のリストを返す() {
        assertTrue(questionMapper.getDraftQuestionsByCreatedUserId(-1).isEmpty());
        assertTrue(questionMapper.getRequestedQuestionsByCreatedUserId(-1).isEmpty());
    }

    @Test
    void insertQuestion_setsGeneratedId() {
        Question q = new Question();
        q.setName("new-question"); q.setDifficulty(difficultyId); q.setStatement("s");
        q.setExplanationInput("i"); q.setExplanationOutput("o"); q.setCreatedUserId(ownerId);
        questionMapper.insertQuestion(q);
        assertTrue(q.getId() > 0);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT is_draft, is_approved FROM questions WHERE id = ?", q.getId());
        assertEquals(true, row.get("is_draft"));
        assertEquals(false, row.get("is_approved"));
    }

    @Test
    void existsQuestionByName_includesDeleted() {
        assertTrue(questionMapper.existsQuestionByName("approved-deleted"));
        assertFalse(questionMapper.existsQuestionByName("no-such-question"));
    }
}
