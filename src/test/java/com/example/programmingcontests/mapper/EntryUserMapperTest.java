package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.ParticipantDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
// 既存の行は消さず、このテスト固有の mail と url を使う
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class EntryUserMapperTest {
    private static final String ENTERED_AT = "2026-11-03T12:00+09:00";

    @Autowired
    private EntryUserMapper entryUserMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int tournamentId;

    @BeforeEach
    void setUp() {
        tournamentId = insertTournament("participant-test-a");
    }

    private int insertTournament(String url) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO tournaments (name, date, description, time_limit, url)"
                        + " VALUES ('春の大会', '2099-04-01T10:00+09:00', '概要', 120, ?) RETURNING id",
                Integer.class, url);
    }

    private void enter(int tournamentId, String name, String mail, String enteredAt) {
        int userId = jdbcTemplate.queryForObject(
                "INSERT INTO users (mail, name, password) VALUES (?, ?, 'hash') RETURNING id",
                Integer.class, mail, name);
        jdbcTemplate.update("INSERT INTO entry_users (user_id, tournament_id, created_at) VALUES (?, ?, ?)",
                userId, tournamentId, OffsetDateTime.parse(enteredAt));
    }

    private List<String> names(int limit, int offset) {
        return entryUserMapper.selectParticipants(tournamentId, limit, offset).stream()
                .map(ParticipantDto::getName).toList();
    }

    @Test
    void エントリーした人を新しい順に返す() {
        enter(tournamentId, "太郎", "participant-taro@example.com", ENTERED_AT);
        enter(tournamentId, "花子", "participant-hanako@example.com", "2026-11-04T09:00+09:00");

        List<ParticipantDto> list = entryUserMapper.selectParticipants(tournamentId, 8, 0);

        assertEquals(List.of("花子", "太郎"), list.stream().map(ParticipantDto::getName).toList());
        assertEquals("participant-hanako@example.com", list.get(0).getMail());
        assertEquals(OffsetDateTime.parse("2026-11-04T09:00+09:00").toInstant(),
                list.get(0).getEnteredAt().toInstant());
    }

    @Test
    void 同じ時刻なら後から登録した順に返しページ間で重複しない() {
        enter(tournamentId, "一", "participant-1@example.com", ENTERED_AT);
        enter(tournamentId, "二", "participant-2@example.com", ENTERED_AT);
        enter(tournamentId, "三", "participant-3@example.com", ENTERED_AT);

        assertEquals(List.of("三", "二"), names(2, 0));
        assertEquals(List.of("一"), names(2, 2));
    }

    @Test
    void ほかの大会の人は含めない() {
        enter(tournamentId, "太郎", "participant-taro@example.com", ENTERED_AT);
        enter(insertTournament("participant-test-b"), "花子", "participant-hanako@example.com", ENTERED_AT);

        assertEquals(List.of("太郎"), names(8, 0));
        assertEquals(1, entryUserMapper.countParticipants(tournamentId));
    }

    @Test
    void エントリーがなければ空で0人() {
        assertEquals(List.of(), names(8, 0));
        assertEquals(0, entryUserMapper.countParticipants(tournamentId));
    }
}
