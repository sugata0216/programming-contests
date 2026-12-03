package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoginUserDetailsServiceTest {
    private UserRepository userRepository;
    private LoginUserDetailsService loginUserDetailsService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        loginUserDetailsService = new LoginUserDetailsService(userRepository);
    }

    @Test
    void loadUserByUsername_returnsLoginUserDetails() {
        User user = new User();
        user.setId(5);
        user.setMail("a@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        when(userRepository.getUserByMail("a@example.com")).thenReturn(user);

        LoginUserDetails details = (LoginUserDetails) loginUserDetailsService.loadUserByUsername("a@example.com");

        assertEquals(5, details.getId());
        assertEquals("太郎", details.getName());
        assertEquals("hash", details.getPassword());
    }

    @Test
    void loadUserByUsername_stripsSurroundingSpaces() {
        when(userRepository.getUserByMail("a@example.com")).thenReturn(new User());

        loginUserDetailsService.loadUserByUsername("  a@example.com  ");

        verify(userRepository).getUserByMail("a@example.com");
    }

    @Test
    void loadUserByUsername_notFound_throwsUsernameNotFound() {
        when(userRepository.getUserByMail("x@example.com")).thenReturn(null);

        UsernameNotFoundException e = assertThrows(UsernameNotFoundException.class, () -> loginUserDetailsService.loadUserByUsername("x@example.com"));
        assertEquals("ユーザーが見つかりません。", e.getMessage());
    }

    @Test
    void loadUserByUsername_null_throwsUsernameNotFound() {
        assertThrows(UsernameNotFoundException.class, () -> loginUserDetailsService.loadUserByUsername(null));
        verify(userRepository, never()).getUserByMail(any());
    }
}
