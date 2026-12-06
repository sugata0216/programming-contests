package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidRoleException;
import com.example.programmingcontests.exception.SelfRoleChangeException;
import com.example.programmingcontests.exception.UserNotFoundException;
import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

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

    private User listUser(int id, String mail, String name, boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(id);
        user.setMail(mail);
        user.setName(name);
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return user;
    }

    @Test
    void 一覧の各ユーザーをロールと本人かどうかつきで詰め替える() {
        when(userRepository.getAllUsers()).thenReturn(List.of(
                listUser(1, "a@example.com", "太郎", true, false),
                listUser(2, "b@example.com", "次郎", false, true),
                listUser(3, "c@example.com", "三郎", false, false)));

        List<UserViewModel> result = userService.getAllUserViewModels(1);

        assertEquals(3, result.size());
        assertEquals(1, result.get(0).getId());
        assertEquals("a@example.com", result.get(0).getMail());
        assertEquals("太郎", result.get(0).getName());
        assertEquals("ADMIN", result.get(0).getRole());
        assertEquals("管理者", result.get(0).getRoleLabel());
        assertTrue(result.get(0).isSelf());
        assertEquals("ORGANIZER", result.get(1).getRole());
        assertEquals("大会運営", result.get(1).getRoleLabel());
        assertFalse(result.get(1).isSelf());
        assertEquals("USER", result.get(2).getRole());
        assertEquals("利用者", result.get(2).getRoleLabel());
        assertFalse(result.get(2).isSelf());
    }

    private LoginUserDetails loginUserDetails(boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail("a@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return new LoginUserDetails(user);
    }

    @Test
    void toViewModel_admin() {
        UserViewModel viewModel = userService.toViewModel(loginUserDetails(true, false));
        assertEquals("太郎", viewModel.getName());
        assertEquals("ADMIN", viewModel.getRole());
        assertEquals("管理者", viewModel.getRoleLabel());
    }

    @Test
    void toViewModel_organizer() {
        UserViewModel viewModel = userService.toViewModel(loginUserDetails(false, true));
        assertEquals("太郎", viewModel.getName());
        assertEquals("ORGANIZER", viewModel.getRole());
        assertEquals("大会運営", viewModel.getRoleLabel());
    }

    @Test
    void toViewModel_user() {
        UserViewModel viewModel = userService.toViewModel(loginUserDetails(false, false));
        assertEquals("太郎", viewModel.getName());
        assertEquals("USER", viewModel.getRole());
        assertEquals("利用者", viewModel.getRoleLabel());
    }
}
