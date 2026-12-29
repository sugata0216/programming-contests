package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Difficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class DifficultyMapperTest {
    @Autowired
    private DifficultyMapper difficultyMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        // data.sql のサンプルデータが子のテーブルから参照しているので、参照している行ごと空にする。
        // TRUNCATE もテストの終わりにロールバックされる
        jdbcTemplate.update("TRUNCATE questions, difficulty CASCADE");
        jdbcTemplate.update("INSERT INTO difficulty (name, estimated_duration) VALUES ('初級', 15)");
        jdbcTemplate.update("INSERT INTO difficulty (name, estimated_duration, points) VALUES ('中級', 30, 300)");
    }

    @Test
    void getAllDifficulties_returnsInIdOrder() {
        List<Difficulty> list = difficultyMapper.getAllDifficulties();
        assertEquals(List.of("初級", "中級"), list.stream().map(Difficulty::getName).toList());
        assertEquals(15, list.get(0).getEstimatedDuration());
        assertEquals(300, list.get(1).getPoints());
    }

    @Test
    void getDifficultyById_unknownId_returnsNull() {
        assertNull(difficultyMapper.getDifficultyById(-1));
    }
}
