package com.example.programmingcontests.security;

import com.example.programmingcontests.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LoginUserDetailsTest {
    private User user(boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail("a@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return user;
    }

    private List<String> authorities(LoginUserDetails details) {
        return details.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }

    @Test
    void admin_whenIsAdmin() {
        LoginUserDetails details = new LoginUserDetails(user(true, false));
        assertEquals("ADMIN", details.getRole());
        assertEquals(List.of("ROLE_ADMIN"), authorities(details));
    }

    @Test
    void admin_whenBothFlags() {
        LoginUserDetails details = new LoginUserDetails(user(true, true));
        assertEquals("ADMIN", details.getRole());
        assertEquals(List.of("ROLE_ADMIN"), authorities(details));
    }

    @Test
    void organizer_whenIsOrganizer() {
        LoginUserDetails details = new LoginUserDetails(user(false, true));
        assertEquals("ORGANIZER", details.getRole());
        assertEquals(List.of("ROLE_ORGANIZER"), authorities(details));
    }

    @Test
    void user_whenNoFlags() {
        LoginUserDetails details = new LoginUserDetails(user(false, false));
        assertEquals("USER", details.getRole());
        assertEquals(List.of("ROLE_USER"), authorities(details));
    }

    @Test
    void username_isMail() {
        LoginUserDetails details = new LoginUserDetails(user(false, false));
        assertEquals("a@example.com", details.getUsername());
    }

    @Test
    void eraseCredentials_clearsPassword() {
        LoginUserDetails details = new LoginUserDetails(user(false, false));
        assertEquals("hash", details.getPassword());
        details.eraseCredentials();
        assertNull(details.getPassword());
    }
}
