package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class TournamentNoticeTokenMapperTest {
    private static final String HASH = "a".repeat(64);

    @Autowired
    private TournamentNoticeTokenMapper tournamentNoticeTokenMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;

    @BeforeEach
    void setUp() {
        userId = jdbcTemplate.queryForObject(
                "INSERT INTO users (mail, name, password) VALUES ('notice-test@example.com', 'n', 'x') RETURNING id", Integer.class);
    }

    // 大会を作り、その大会のトークンを HASH で保存する。大会の id を返す
    private int insertTournamentAndToken(String startsIn, String status, boolean published, boolean deleted) {
        int tournamentId = jdbcTemplate.queryForObject(
                "INSERT INTO tournaments (name, date, description, time_limit, url, status, is_published, is_deleted)"
                        + " VALUES ('t', current_timestamp + ?::interval, 'd', 60, 'notice-test', ?, ?, ?) RETURNING id",
                Integer.class, startsIn, status, published, deleted);
        tournamentNoticeTokenMapper.insertToken(token(tournamentId, HASH));
        return tournamentId;
    }

    private TournamentNoticeToken token(int tournamentId, String hash) {
        TournamentNoticeToken token = new TournamentNoticeToken();
        token.setUserId(userId);
        token.setTournamentId(tournamentId);
        token.setTokenHash(hash);
        return token;
    }

    @Test
    void 開催前の公開済みの大会ならトークンの利用者と大会のURLを返す() {
        insertTournamentAndToken("1 hour", "before", true, false);

        VerificationTargetDto target = tournamentNoticeTokenMapper.getVerificationTarget(HASH);

        assertEquals(userId, target.getUserId());
        assertEquals("notice-test", target.getTournamentUrl());
        assertNull(tournamentNoticeTokenMapper.getVerificationTarget("b".repeat(64)));
    }

    @Test
    void 開始日時を過ぎたら使えない() {
        insertTournamentAndToken("-1 minute", "before", true, false);
        assertNull(tournamentNoticeTokenMapper.getVerificationTarget(HASH));
    }

    @Test
    void 開催中なら使えない() {
        insertTournamentAndToken("1 hour", "ongoing", true, false);
        assertNull(tournamentNoticeTokenMapper.getVerificationTarget(HASH));
    }

    @Test
    void 未公開なら使えない() {
        insertTournamentAndToken("1 hour", "before", false, false);
        assertNull(tournamentNoticeTokenMapper.getVerificationTarget(HASH));
    }

    @Test
    void 削除済みなら使えない() {
        insertTournamentAndToken("1 hour", "before", true, true);
        assertNull(tournamentNoticeTokenMapper.getVerificationTarget(HASH));
    }

    @Test
    void 同じ利用者と大会のトークンは2つ保存できない() {
        int tournamentId = insertTournamentAndToken("1 hour", "before", true, false);

        assertThrows(DuplicateKeyException.class,
                () -> tournamentNoticeTokenMapper.insertToken(token(tournamentId, "b".repeat(64))));
    }
}
