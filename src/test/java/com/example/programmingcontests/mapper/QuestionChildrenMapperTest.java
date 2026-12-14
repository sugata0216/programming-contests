package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.ModelAnswer;
import com.example.programmingcontests.entity.Section;
import com.example.programmingcontests.entity.Testcase;
import java.util.List;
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
class QuestionChildrenMapperTest {
    @Autowired
    private SectionMapper sectionMapper;

    @Autowired
    private TestcaseMapper testcaseMapper;

    @Autowired
    private ModelAnswerMapper modelAnswerMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;
    private int languageId;
    private int questionId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM model_answers");
        jdbcTemplate.update("DELETE FROM testcases");
        jdbcTemplate.update("DELETE FROM sections");
        jdbcTemplate.update("DELETE FROM questions");
        jdbcTemplate.update("DELETE FROM users");
        jdbcTemplate.update("DELETE FROM difficulty");
        jdbcTemplate.update("DELETE FROM languages");
        jdbcTemplate.update("INSERT INTO difficulty (name, estimated_duration) VALUES ('easy', 10)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('owner@example.com', 'owner', 'x', true)");
        jdbcTemplate.update("INSERT INTO languages (name, version, judge0_language_id) VALUES ('Java', 'OpenJDK 13.0.1', 62)");
        int difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty", Integer.class);
        userId = jdbcTemplate.queryForObject("SELECT id FROM users", Integer.class);
        languageId = jdbcTemplate.queryForObject("SELECT id FROM languages", Integer.class);
        jdbcTemplate.update(
                "INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output, created_user_id)"
                        + " VALUES ('q', ?, 's', 'i', 'o', ?)", difficultyId, userId);
        questionId = jdbcTemplate.queryForObject("SELECT id FROM questions", Integer.class);
    }

    @Test
    void insertSection_savesRow() {
        Section section = new Section();
        section.setQuestionId(questionId);
        section.setName("制約");
        section.setContent("1 <= N <= 10");
        section.setDisplayOrder(1);
        sectionMapper.insertSection(section);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT question_id, name, content, display_order, created_at FROM sections WHERE question_id = ?", questionId);
        assertEquals(questionId, row.get("question_id"));
        assertEquals("制約", row.get("name"));
        assertEquals("1 <= N <= 10", row.get("content"));
        assertEquals(1, row.get("display_order"));
        assertNotNull(row.get("created_at"));
    }

    @Test
    void insertTestcase_savesRow() {
        Testcase testcase = new Testcase();
        testcase.setQuestionId(questionId);
        testcase.setStdin(null);
        testcase.setExpectedOutput("42");
        testcase.setSample(true);
        testcase.setDisplayOrder(1);
        testcaseMapper.insertTestcase(testcase);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT question_id, stdin, expected_output, is_sample, display_order FROM testcases WHERE question_id = ?", questionId);
        assertEquals(questionId, row.get("question_id"));
        assertNull(row.get("stdin"));
        assertEquals("42", row.get("expected_output"));
        assertEquals(true, row.get("is_sample"));
        assertEquals(1, row.get("display_order"));
    }

    @Test
    void insertModelAnswer_savesRow() {
        ModelAnswer modelAnswer = new ModelAnswer();
        modelAnswer.setQuestionId(questionId);
        modelAnswer.setLanguageId(languageId);
        modelAnswer.setAnswer("print(42)");
        modelAnswer.setCreatedUserId(userId);
        modelAnswerMapper.insertModelAnswer(modelAnswer);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT question_id, language_id, answer, created_user_id, created_at, updated_user_id FROM model_answers WHERE question_id = ?", questionId);
        assertEquals(questionId, row.get("question_id"));
        assertEquals(languageId, row.get("language_id"));
        assertEquals("print(42)", row.get("answer"));
        assertEquals(userId, row.get("created_user_id"));
        assertNotNull(row.get("created_at"));
        assertNull(row.get("updated_user_id"));
    }

    @Test
    void 問題ごとに取得し削除できる() {
        jdbcTemplate.update("INSERT INTO sections (question_id, name, content, display_order) VALUES (?, 'b', 'B', 2), (?, 'a', 'A', 1)",
                questionId, questionId);
        jdbcTemplate.update("INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)"
                + " VALUES (?, '2', 'out2', false, 2), (?, NULL, 'out1', true, 1)", questionId, questionId);
        jdbcTemplate.update("INSERT INTO model_answers (question_id, language_id, answer, created_user_id) VALUES (?, ?, 'code', ?)",
                questionId, languageId, userId);

        List<Section> sections = sectionMapper.getSectionsByQuestionId(questionId);
        assertEquals(List.of("a", "b"), sections.stream().map(Section::getName).toList());
        assertEquals("A", sections.get(0).getContent());
        List<Testcase> testcases = testcaseMapper.getTestcasesByQuestionId(questionId);
        assertEquals(List.of("out1", "out2"), testcases.stream().map(Testcase::getExpectedOutput).toList());
        assertNull(testcases.get(0).getStdin());
        assertTrue(testcases.get(0).isSample());
        assertFalse(testcases.get(1).isSample());
        List<ModelAnswer> modelAnswers = modelAnswerMapper.getModelAnswersByQuestionId(questionId);
        assertEquals(1, modelAnswers.size());
        assertEquals(languageId, modelAnswers.get(0).getLanguageId());
        assertEquals("code", modelAnswers.get(0).getAnswer());

        sectionMapper.deleteSectionsByQuestionId(questionId);
        testcaseMapper.deleteTestcasesByQuestionId(questionId);
        modelAnswerMapper.deleteModelAnswersByQuestionId(questionId);

        assertTrue(sectionMapper.getSectionsByQuestionId(questionId).isEmpty());
        assertTrue(testcaseMapper.getTestcasesByQuestionId(questionId).isEmpty());
        assertTrue(modelAnswerMapper.getModelAnswersByQuestionId(questionId).isEmpty());
    }
}
