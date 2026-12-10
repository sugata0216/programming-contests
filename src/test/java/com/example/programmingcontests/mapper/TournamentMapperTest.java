package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Tournament;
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

    // 出題テスト用の問題を1件登録し、id を返す。作成者のユーザーも mail を変えて作る
    private int insertQuestion(String name) {
        String mail = name + "-owner@example.com";
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES (?, 'owner', 'x', true)", mail);
        int userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = ?", Integer.class, mail);
        int difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty ORDER BY id LIMIT 1", Integer.class);
        jdbcTemplate.update("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id) VALUES (?, ?, 's', 'i', 'o', false, true, ?)",
                name, difficultyId, userId);
        return jdbcTemplate.queryForObject("SELECT id FROM questions WHERE name = ?", Integer.class, name);
    }

    @Test
    void 一覧は削除済みを除き開始日時の新しい順に返す() {
        Tournament april = newTournament("list-april-2099", null);
        tournamentMapper.insertTournament(april);
        Tournament may = newTournament("list-may-2099", null);
        may.setDate(OffsetDateTime.parse("2099-05-01T10:00+09:00"));
        tournamentMapper.insertTournament(may);
        Tournament deleted = newTournament("list-deleted-2099", null);
        tournamentMapper.insertTournament(deleted);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", deleted.getId());

        List<Integer> ids = tournamentMapper.selectAllForAdmin().stream().map(Tournament::getId).toList();

        assertTrue(ids.contains(april.getId()));
        assertTrue(ids.indexOf(may.getId()) < ids.indexOf(april.getId()));
        assertFalse(ids.contains(deleted.getId()));
    }

    @Test
    void idで取得できる() {
        Tournament tournament = newTournament("select-by-id-2099", 30);
        tournamentMapper.insertTournament(tournament);

        Tournament found = tournamentMapper.selectTournamentById(tournament.getId());

        assertEquals("春の大会", found.getName());
        assertEquals("select-by-id-2099", found.getUrl());
        assertEquals(120, found.getTimeLimit());
        assertEquals(30, found.getStopRemainingTime());
        assertEquals("before", found.getStatus());
        assertEquals(false, found.getIsPublished());
        assertTrue(OffsetDateTime.parse("2099-04-01T10:00+09:00").isEqual(found.getDate()));
    }

    @Test
    void 削除済みや存在しないidはnull() {
        Tournament tournament = newTournament("select-deleted-2099", null);
        tournamentMapper.insertTournament(tournament);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", tournament.getId());

        assertNull(tournamentMapper.selectTournamentById(tournament.getId()));
        assertNull(tournamentMapper.selectTournamentById(-1));
    }

    @Test
    void 出題問題のidを出題順に返す() {
        int a = insertQuestion("出題順テストA");
        int b = insertQuestion("出題順テストB");
        Tournament tournament = newTournament("question-order-2099", null);
        tournamentMapper.insertTournament(tournament);
        tournamentMapper.insertQuestionList(tournament.getId(), a, 2);
        tournamentMapper.insertQuestionList(tournament.getId(), b, 1);

        assertEquals(List.of(b, a), tournamentMapper.selectQuestionIdsByTournamentId(tournament.getId()));
    }

    @Test
    void 下書きなら更新して1を返しupdated_atが入る() {
        Tournament tournament = newTournament("update-draft-2099", 30);
        tournamentMapper.insertTournament(tournament);
        tournament.setName("夏の大会");
        tournament.setDate(OffsetDateTime.parse("2099-07-01T13:00+09:00"));
        tournament.setDescription("新しい概要");
        tournament.setTimeLimit(90);
        tournament.setStopRemainingTime(null);
        tournament.setUrl("update-draft-new-2099");

        int updated = tournamentMapper.updateDraftTournament(tournament);

        assertEquals(1, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM tournaments WHERE id = ?", tournament.getId());
        assertEquals("夏の大会", row.get("name"));
        assertEquals("新しい概要", row.get("description"));
        assertEquals(90, row.get("time_limit"));
        assertNull(row.get("stop_remaining_time"));
        assertEquals("update-draft-new-2099", row.get("url"));
        assertNotNull(row.get("updated_at"));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tournaments WHERE id = ?"
                + " AND date = '2099-07-01T13:00+09:00'::timestamptz", Integer.class, tournament.getId()));
    }

    @Test
    void 公開済みや開催中なら更新せず0を返す() {
        Tournament published = newTournament("update-published-2099", null);
        tournamentMapper.insertTournament(published);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true WHERE id = ?", published.getId());
        Tournament ongoing = newTournament("update-ongoing-2099", null);
        tournamentMapper.insertTournament(ongoing);
        jdbcTemplate.update("UPDATE tournaments SET status = 'ongoing' WHERE id = ?", ongoing.getId());
        published.setName("変えた名前");
        ongoing.setName("変えた名前");

        assertEquals(0, tournamentMapper.updateDraftTournament(published));
        assertEquals(0, tournamentMapper.updateDraftTournament(ongoing));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tournaments WHERE id IN (?, ?)"
                + " AND name = '変えた名前'", Integer.class, published.getId(), ongoing.getId()));
    }

    @Test
    void 出題問題をまとめて消せる() {
        int a = insertQuestion("削除テストA");
        int b = insertQuestion("削除テストB");
        Tournament tournament = newTournament("delete-question-list-2099", null);
        tournamentMapper.insertTournament(tournament);
        tournamentMapper.insertQuestionList(tournament.getId(), a, 1);
        tournamentMapper.insertQuestionList(tournament.getId(), b, 2);

        tournamentMapper.deleteQuestionList(tournament.getId());

        assertTrue(tournamentMapper.selectQuestionIdsByTournamentId(tournament.getId()).isEmpty());
    }
}
