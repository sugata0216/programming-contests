package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.UserNotFoundException;
import com.example.programmingcontests.security.LoginUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginUserDetailsServiceTest {
    private UserService userService;
    private LoginUserDetailsService loginUserDetailsService;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        loginUserDetailsService = new LoginUserDetailsService(userService);
    }

    @Test
    void loadUserByUsername_returnsLoginUserDetails() {
        User user = new User();
        user.setId(5);
        user.setMail("a@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        when(userService.getUserByMail("a@example.com")).thenReturn(user);

        LoginUserDetails details = (LoginUserDetails) loginUserDetailsService.loadUserByUsername("a@example.com");

        assertEquals(5, details.getId());
        assertEquals("太郎", details.getName());
        assertEquals("hash", details.getPassword());
    }

    @Test
    void loadUserByUsername_notFound_throwsUsernameNotFound() {
        when(userService.getUserByMail("x@example.com")).thenThrow(new UserNotFoundException("ユーザーが見つかりません。"));

        assertThrows(UsernameNotFoundException.class, () -> loginUserDetailsService.loadUserByUsername("x@example.com"));
    }
}
