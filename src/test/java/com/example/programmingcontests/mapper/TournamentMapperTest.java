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
}
