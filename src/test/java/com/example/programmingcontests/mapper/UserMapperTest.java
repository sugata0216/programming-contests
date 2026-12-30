package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.RoleCountDto;
import com.example.programmingcontests.entity.User;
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
class UserMapperTest {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;
    private int adminId;

    @BeforeEach
    void setUp() {
        // data.sql のサンプルデータが子のテーブルから参照しているので、参照している行ごと空にする。
        // TRUNCATE もテストの終わりにロールバックされる
        jdbcTemplate.update("TRUNCATE users CASCADE");
        jdbcTemplate.update("INSERT INTO users (mail, name, password) VALUES ('user@example.com', 'user', 'x')");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_admin, is_active) VALUES ('admin@example.com', 'admin', 'x', true, false)");
        userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = 'user@example.com'", Integer.class);
        adminId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = 'admin@example.com'", Integer.class);
    }

    private void insertUser(String mail, String name, boolean isAdmin, boolean isOrganizer) {
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_admin, is_organizer) VALUES (?, ?, 'x', ?, ?)",
                mail, name, isAdmin, isOrganizer);
    }

    private List<String> searchMails(String keyword, String role) {
        List<String> mails = userMapper.selectUsers(keyword, role, 8, 0).stream().map(User::getMail).toList();
        // 人数は、一覧と同じ条件で数える
        assertEquals(mails.size(), userMapper.countUsers(keyword, role));
        return mails;
    }

    @Test
    void 名前かメールアドレスの一部で大文字と小文字を区別せずに探す() {
        insertUser("hanako@example.com", "山田 Hana", false, false);
        insertUser("jiro@example.com", "山田 次郎", false, false);

        assertEquals(List.of("hanako@example.com", "jiro@example.com"), searchMails("山田", ""));
        assertEquals(List.of("jiro@example.com"), searchMails("JIRO@", ""));
        assertEquals(List.of("hanako@example.com"), searchMails("hANA", ""));
        assertEquals(List.of(), searchMails("いない人", ""));
    }

    @Test
    void 検索語の記号は文字のまま探す() {
        insertUser("a_b@example.com", "100%", false, false);

        assertEquals(List.of("a_b@example.com"), searchMails("%", ""));
        assertEquals(List.of("a_b@example.com"), searchMails("_", ""));
    }

    @Test
    void ロールで絞り込み両方のフラグが立つ行は管理者として扱う() {
        insertUser("organizer@example.com", "運営", false, true);
        insertUser("both@example.com", "兼任", true, true);

        assertEquals(List.of("user@example.com"), searchMails("", "user"));
        assertEquals(List.of("organizer@example.com"), searchMails("", "organizer"));
        assertEquals(List.of("admin@example.com", "both@example.com"), searchMails("", "admin"));
        // 検索語とロールの両方に合う人だけ
        assertEquals(List.of("both@example.com"), searchMails("兼任", "admin"));
        assertEquals(List.of(), searchMails("兼任", "organizer"));

        RoleCountDto count = userMapper.countUsersByRole();
        assertEquals(1, count.getUserCount());
        assertEquals(1, count.getOrganizerCount());
        assertEquals(2, count.getAdminCount());
    }

    @Test
    void 一覧は指定した範囲だけをid順に返す() {
        insertUser("third@example.com", "3人目", false, false);

        assertEquals(List.of("user@example.com", "admin@example.com"),
                userMapper.selectUsers("", "", 2, 0).stream().map(User::getMail).toList());
        assertEquals(List.of("third@example.com"),
                userMapper.selectUsers("", "", 2, 2).stream().map(User::getMail).toList());
        assertEquals(3, userMapper.countUsers("", ""));
    }

    @Test
    void 一覧はid順で無効なユーザーも含みパスワードは取らない() {
        List<User> users = userMapper.selectUsers("", "", 8, 0);

        assertEquals(2, users.size());
        User user = users.get(0);
        User admin = users.get(1);

        assertEquals(userId, user.getId());
        assertEquals("user@example.com", user.getMail());
        assertEquals("user", user.getName());
        assertFalse(user.isAdmin());
        assertFalse(user.isOrganizer());
        assertTrue(user.isActive());
        assertNull(user.getAuthenticatedAt());
        assertNotNull(user.getCreatedAt());
        assertNull(user.getPassword());

        assertEquals(adminId, admin.getId());
        assertTrue(admin.isAdmin());
        assertFalse(admin.isActive());
    }

    @Test
    void ロールを更新すると2つのフラグが変わり1件と返る() {
        User user = new User();
        user.setId(userId);
        user.setOrganizer(true);
        user.setAdmin(false);

        assertEquals(1, userMapper.updateRole(user));

        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject("SELECT is_organizer FROM users WHERE id = ?", Boolean.class, userId));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject("SELECT is_admin FROM users WHERE id = ?", Boolean.class, userId));
        // ほかのユーザーは変わらない
        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject("SELECT is_admin FROM users WHERE id = ?", Boolean.class, adminId));
    }

    @Test
    void いないユーザーなら0件と返る() {
        User user = new User();
        user.setId(-1);
        assertEquals(0, userMapper.updateRole(user));
    }

    @Test
    void getUserByMail_returnsUserWithPassword() {
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('org@example.com', 'org', 'hashed', true)");

        User org = userMapper.getUserByMail("org@example.com");
        assertEquals("org@example.com", org.getMail());
        assertEquals("org", org.getName());
        assertEquals("hashed", org.getPassword());
        assertFalse(org.isAdmin());
        assertTrue(org.isOrganizer());

        User admin = userMapper.getUserByMail("admin@example.com");
        assertEquals("x", admin.getPassword());
        assertTrue(admin.isAdmin());
        assertFalse(admin.isOrganizer());
    }

    @Test
    void getUserByMail_unknownMail_returnsNull() {
        assertNull(userMapper.getUserByMail("none@example.com"));
    }

    @Test
    void パスワードを更新すると本人の行だけ変わり1件と返る() {
        User user = new User();
        user.setId(userId);
        user.setPassword("newhash");

        assertEquals(1, userMapper.updatePassword(user));
        assertEquals("newhash", userMapper.getUserByMail("user@example.com").getPassword());
        assertEquals("x", userMapper.getUserByMail("admin@example.com").getPassword());
    }

    @Test
    void 管理者のメールアドレスだけをid順に返す() {
        // setUp の admin@example.com は is_active = false の管理者
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_admin) VALUES ('admin2@example.com', 'admin2', 'x', true)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('organizer@example.com', 'organizer', 'x', true)");

        assertEquals(List.of("admin@example.com", "admin2@example.com"), userMapper.getAdminMails());
    }

    @Test
    void 利用者だけをid順に取得し無効なユーザーも含む() {
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('organizer@example.com', 'o', 'x', true)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_active) VALUES ('inactive@example.com', 'i', 'x', false)");

        List<User> users = userMapper.getGeneralUsers();

        assertEquals(List.of("user@example.com", "inactive@example.com"), users.stream().map(User::getMail).toList());
        assertEquals(userId, users.get(0).getId());
    }

    @Test
    void 認証日時を今にするのは指定したユーザーだけ() {
        assertEquals(1, userMapper.updateAuthenticatedAt(userId));

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT count(*) FROM users WHERE id = ? AND authenticated_at = current_timestamp", Integer.class, userId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT count(*) FROM users WHERE id = ? AND authenticated_at IS NULL", Integer.class, adminId));
    }
}
