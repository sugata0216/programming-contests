package com.example.programmingcontests.mapper;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// H2 に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("h2")
class DataSqlTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    private void runDataSql() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("data.sql"));
        DatabasePopulatorUtils.execute(populator, dataSource);
    }

    @Test
    void dataSql_insertsDifficultiesAndLanguages() {
        runDataSql();
        assertEquals(List.of("初級", "中級", "上級", "超級"),
                jdbcTemplate.queryForList("SELECT name FROM difficulty ORDER BY id", String.class));
        assertEquals(List.of(15, 30, 60, 90),
                jdbcTemplate.queryForList("SELECT estimated_duration FROM difficulty ORDER BY id", Integer.class));
        assertEquals(List.of("Java", "Python", "JavaScript", "PHP", "C", "C++", "C#"),
                jdbcTemplate.queryForList("SELECT name FROM languages ORDER BY id", String.class));
        assertEquals(List.of(62, 71, 63, 68, 50, 54, 51),
                jdbcTemplate.queryForList("SELECT judge0_language_id FROM languages ORDER BY id", Integer.class));
    }

    @Test
    void dataSql_runTwice_doesNotDuplicate() {
        runDataSql();
        runDataSql();
        assertEquals(4, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM difficulty", Integer.class));
        assertEquals(7, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM languages", Integer.class));
    }

    @Test
    void h2Profile_doesNotLoadDataSqlAutomatically() {
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM languages", Integer.class));
    }
}
