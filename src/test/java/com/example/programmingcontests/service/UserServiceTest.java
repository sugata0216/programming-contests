package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidRoleException;
import com.example.programmingcontests.exception.SelfRoleChangeException;
import com.example.programmingcontests.exception.UserNotFoundException;
import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceTest {
    private UserRepository userRepository;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        userService = new UserService(userRepository);
    }

    private UserRoleForm form(String role) {
        UserRoleForm form = new UserRoleForm();
        form.setRole(role);
        return form;
    }

    private User changeAndCapture(String role) {
        when(userRepository.updateRole(any())).thenReturn(1);
        userService.changeRole(2, form(role), 1);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).updateRole(captor.capture());
        return captor.getValue();
    }

    @Test
    void 管理者にするとis_adminだけtrue() {
        User user = changeAndCapture("admin");
        assertEquals(2, user.getId());
        assertTrue(user.isAdmin());
        assertFalse(user.isOrganizer());
    }

    @Test
    void 大会運営にするとis_organizerだけtrue() {
        User user = changeAndCapture("organizer");
        assertFalse(user.isAdmin());
        assertTrue(user.isOrganizer());
    }

    @Test
    void 利用者にすると両方false() {
        User user = changeAndCapture("user");
        assertFalse(user.isAdmin());
        assertFalse(user.isOrganizer());
    }

    @Test
    void ロールが空なら入力エラー() {
        assertThrows(InvalidRoleException.class, () -> userService.changeRole(2, form(""), 1));
        assertThrows(InvalidRoleException.class, () -> userService.changeRole(2, form(null), 1));
        verify(userRepository, never()).updateRole(any());
    }

    @Test
    void 知らないロールなら入力エラー() {
        assertThrows(InvalidRoleException.class, () -> userService.changeRole(2, form("owner"), 1));
        verify(userRepository, never()).updateRole(any());
    }

    @Test
    void 自分自身なら入力エラー() {
        assertThrows(SelfRoleChangeException.class, () -> userService.changeRole(1, form("user"), 1));
        verify(userRepository, never()).updateRole(any());
    }

    @Test
    void ユーザーがいなければ見つからない() {
        when(userRepository.updateRole(any())).thenReturn(0);
        assertThrows(UserNotFoundException.class, () -> userService.changeRole(99, form("admin"), 1));
    }

    @Test
    void getUserByMail_returnsUser() {
        User user = new User();
        when(userRepository.getUserByMail("a@example.com")).thenReturn(user);
        assertSame(user, userService.getUserByMail("a@example.com"));
    }

    @Test
    void getUserByMail_stripsSurroundingSpaces() {
        when(userRepository.getUserByMail("a@example.com")).thenReturn(new User());
        userService.getUserByMail("  a@example.com  ");
        verify(userRepository).getUserByMail("a@example.com");
    }

    @Test
    void getUserByMail_notFound_throws() {
        when(userRepository.getUserByMail("a@example.com")).thenReturn(null);
        UserNotFoundException e = assertThrows(UserNotFoundException.class, () -> userService.getUserByMail("a@example.com"));
        assertEquals("ユーザーが見つかりません。", e.getMessage());
    }

    @Test
    void getUserByMail_null_throws() {
        assertThrows(UserNotFoundException.class, () -> userService.getUserByMail(null));
        verify(userRepository, never()).getUserByMail(any());
    }
}
