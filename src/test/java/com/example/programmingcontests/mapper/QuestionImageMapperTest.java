package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.QuestionImage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuestionImageMapperTest {
    @Autowired
    private QuestionImageMapper questionImageMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;
    private int questionId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM question_images");
        jdbcTemplate.update("DELETE FROM questions");
        jdbcTemplate.update("DELETE FROM users");
        jdbcTemplate.update("DELETE FROM difficulty");
        jdbcTemplate.update("INSERT INTO difficulty (name, estimated_duration) VALUES ('easy', 10)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('owner@example.com', 'owner', 'x', true)");
        int difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty", Integer.class);
        userId = jdbcTemplate.queryForObject("SELECT id FROM users", Integer.class);
        jdbcTemplate.update(
                "INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output, created_user_id)"
                        + " VALUES ('q', ?, 's', 'i', 'o', ?)", difficultyId, userId);
        questionId = jdbcTemplate.queryForObject("SELECT id FROM questions", Integer.class);
    }

    private QuestionImage newImage(String name) {
        QuestionImage image = new QuestionImage();
        image.setQuestionId(questionId);
        image.setName(name);
        image.setTitle("figure.png");
        image.setMimetype("image/png");
        image.setCreatedUserId(userId);
        return image;
    }

    @Test
    void insertQuestionImage_thenGetByName() {
        String name = UUID.randomUUID().toString();
        questionImageMapper.insertQuestionImage(newImage(name));

        QuestionImage found = questionImageMapper.getQuestionImageByName(name);

        assertNotNull(found);
        assertEquals(name, found.getName());
        assertEquals("figure.png", found.getTitle());
        assertEquals("image/png", found.getMimetype());
        assertEquals(questionId, found.getQuestionId());
    }

    @Test
    void existsQuestionImageByName_trueOnlyForSavedName() {
        String name = UUID.randomUUID().toString();
        questionImageMapper.insertQuestionImage(newImage(name));

        assertTrue(questionImageMapper.existsQuestionImageByName(name));
        assertFalse(questionImageMapper.existsQuestionImageByName(UUID.randomUUID().toString()));
    }

    @Test
    void getQuestionImageByName_unknown_returnsNull() {
        assertNull(questionImageMapper.getQuestionImageByName(UUID.randomUUID().toString()));
    }

    @Test
    void 問題ごとの画像の枚数を数える() {
        assertEquals(0, questionImageMapper.countQuestionImagesByQuestionId(questionId));
        questionImageMapper.insertQuestionImage(newImage(UUID.randomUUID().toString()));
        questionImageMapper.insertQuestionImage(newImage(UUID.randomUUID().toString()));

        assertEquals(2, questionImageMapper.countQuestionImagesByQuestionId(questionId));
    }
}
