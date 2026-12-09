package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Tournament;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
// ほかのテーブルが大会を参照しているので、tournaments は消さず、テストごとに固有の url を使う
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class TournamentMapperTest {
    @Autowired
    private TournamentMapper tournamentMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Tournament newTournament(String url, Integer stopRemainingTime) {
        Tournament tournament = new Tournament();
        tournament.setName("春の大会");
        tournament.setDate(OffsetDateTime.parse("2099-04-01T10:00+09:00"));
        tournament.setDescription("概要");
        tournament.setTimeLimit(120);
        tournament.setStopRemainingTime(stopRemainingTime);
        tournament.setUrl(url);
        return tournament;
    }

    @Test
    void 登録すると採番されたidが入り下書きの既定値で保存される() {
        Tournament tournament = newTournament("spring-2099", 30);

        tournamentMapper.insertTournament(tournament);

        assertTrue(tournament.getId() > 0);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM tournaments WHERE id = ?", tournament.getId());
        assertEquals("before", row.get("status"));
        assertEquals(false, row.get("is_published"));
        assertEquals(false, row.get("is_deleted"));
        assertEquals(120, row.get("time_limit"));
        assertEquals(30, row.get("stop_remaining_time"));
        assertEquals("spring-2099", row.get("url"));
        assertNotNull(row.get("created_at"));
    }

    @Test
    void 更新停止がnullならNULLで保存される() {
        Tournament tournament = newTournament("null-stop-2099", null);

        tournamentMapper.insertTournament(tournament);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tournaments WHERE id = ? AND stop_remaining_time IS NULL", Integer.class, tournament.getId());
        assertEquals(1, count);
    }

    @Test
    void URLが使われていればtrueを返す() {
        tournamentMapper.insertTournament(newTournament("used-url-2099", 30));

        assertTrue(tournamentMapper.existsTournamentByUrl("used-url-2099"));
        assertFalse(tournamentMapper.existsTournamentByUrl("unused-url-2099"));
    }

    @Test
    void 論理削除済みの大会のURLもtrueを返す() {
        jdbcTemplate.update("INSERT INTO tournaments (name, date, description, time_limit, url, is_deleted)"
                + " VALUES ('削除済み', now(), '', 60, 'deleted-url-2099', true)");

        assertTrue(tournamentMapper.existsTournamentByUrl("deleted-url-2099"));
    }

    @Test
    void 出題する問題を順番付きで登録できる() {
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer)"
                + " VALUES ('question-list-owner@example.com', 'owner', 'x', true)");
        int userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE mail = 'question-list-owner@example.com'", Integer.class);
        int difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty ORDER BY id LIMIT 1", Integer.class);
        jdbcTemplate.update("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id) VALUES ('出題テスト用の問題', ?, 's', 'i', 'o', false, true, ?)",
                difficultyId, userId);
        int questionId = jdbcTemplate.queryForObject(
                "SELECT id FROM questions WHERE name = '出題テスト用の問題'", Integer.class);
        Tournament tournament = newTournament("question-list-2099", null);
        tournamentMapper.insertTournament(tournament);

        tournamentMapper.insertQuestionList(tournament.getId(), questionId, 1);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT question_id, question_order FROM question_list WHERE tournament_id = ?", tournament.getId());
        assertEquals(questionId, row.get("question_id"));
        assertEquals(1, row.get("question_order"));
    }
}
