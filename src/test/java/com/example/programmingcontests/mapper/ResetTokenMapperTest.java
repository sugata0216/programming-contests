package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.ResetToken;
import org.junit.jupiter.api.BeforeEach;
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
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class ResetTokenMapperTest {
    @Autowired
    private ResetTokenMapper resetTokenMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userA;
    private int userB;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM reset_tokens");
        userA = jdbcTemplate.queryForObject(
                "INSERT INTO users (mail, name, password) VALUES ('reset-a@example.com', 'a', 'x') RETURNING id", Integer.class);
        userB = jdbcTemplate.queryForObject(
                "INSERT INTO users (mail, name, password) VALUES ('reset-b@example.com', 'b', 'x') RETURNING id", Integer.class);
    }

    private ResetToken insert(String token, int userId, OffsetDateTime expiredDate) {
        ResetToken resetToken = new ResetToken();
        resetToken.setToken(token);
        resetToken.setUserId(userId);
        resetToken.setExpiredDate(expiredDate);
        resetTokenMapper.insertResetToken(resetToken);
        return resetToken;
    }

    @Test
    void トークンを保存すると採番されたidが入る() {
        OffsetDateTime expiredDate = OffsetDateTime.now().plusMinutes(60);

        ResetToken resetToken = insert("hash-a", userA, expiredDate);

        assertTrue(resetToken.getId() > 0);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM reset_tokens WHERE id = ?", resetToken.getId());
        assertEquals("hash-a", row.get("token"));
        assertEquals(userA, row.get("user_id"));
        assertNotNull(row.get("created_at"));
        OffsetDateTime saved = jdbcTemplate.queryForObject(
                "SELECT expired_date FROM reset_tokens WHERE id = ?", OffsetDateTime.class, resetToken.getId());
        assertEquals(expiredDate.toInstant().toEpochMilli(), saved.toInstant().toEpochMilli());
    }

    @Test
    void 期限内のトークンを読める() {
        ResetToken inserted = insert("hash-a", userA, OffsetDateTime.now().plusMinutes(60));

        ResetToken found = resetTokenMapper.getUsableResetToken("hash-a");
        ResetToken locked = resetTokenMapper.getUsableResetTokenForUpdate("hash-a");

        assertEquals(inserted.getId(), found.getId());
        assertEquals("hash-a", found.getToken());
        assertEquals(userA, found.getUserId());
        assertNotNull(found.getExpiredDate());
        assertNotNull(found.getCreatedAt());
        assertEquals(inserted.getId(), locked.getId());
        assertEquals(userA, locked.getUserId());
    }

    @Test
    void 期限切れのトークンは読めない() {
        insert("hash-a", userA, OffsetDateTime.now().minusMinutes(1));

        assertNull(resetTokenMapper.getUsableResetToken("hash-a"));
        assertNull(resetTokenMapper.getUsableResetTokenForUpdate("hash-a"));
    }

    @Test
    void 存在しないトークンは読めない() {
        insert("hash-a", userA, OffsetDateTime.now().plusMinutes(60));

        assertNull(resetTokenMapper.getUsableResetToken("hash-x"));
        assertNull(resetTokenMapper.getUsableResetTokenForUpdate("hash-x"));
    }

    @Test
    void ユーザーのトークンだけを削除する() {
        OffsetDateTime expiredDate = OffsetDateTime.now().plusMinutes(60);
        insert("hash-a1", userA, expiredDate);
        insert("hash-a2", userA, expiredDate);
        insert("hash-b", userB, expiredDate);

        int deleted = resetTokenMapper.deleteResetTokensByUserId(userA);

        assertEquals(2, deleted);
        assertEquals(1, jdbcTemplate.queryForObject("SELECT count(*) FROM reset_tokens", Integer.class));
        assertEquals("hash-b", jdbcTemplate.queryForObject("SELECT token FROM reset_tokens", String.class));
    }
}
