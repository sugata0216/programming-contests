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

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class DataSqlTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    private void runDataSql() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("data.sql"));
        // アプリ（spring.sql.init.encoding=UTF-8）と同じく UTF-8 で読む。指定しないと JVM の既定の文字コードで読まれる
        populator.setSqlScriptEncoding("UTF-8");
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
}
