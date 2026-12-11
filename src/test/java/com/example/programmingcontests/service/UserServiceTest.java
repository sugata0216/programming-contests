package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidPasswordChangeInputException;
import com.example.programmingcontests.exception.InvalidRoleException;
import com.example.programmingcontests.exception.SelfRoleChangeException;
import com.example.programmingcontests.exception.UserNotFoundException;
import com.example.programmingcontests.form.PasswordChangeForm;
import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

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
        userService = new UserService(userRepository, new BCryptPasswordEncoder());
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

    // パスワード変更

    // ログイン後のセッションと同じく、パスワードのハッシュを消した状態にする
    private LoginUserDetails passwordLoginUser() {
        User user = new User();
        user.setId(1);
        user.setMail("user@example.com");
        user.setPassword("x");
        LoginUserDetails loginUser = new LoginUserDetails(user);
        loginUser.eraseCredentials();
        return loginUser;
    }

    private void changePassword(String current, String newPassword, String confirm) {
        User saved = new User();
        saved.setId(1);
        saved.setMail("user@example.com");
        saved.setPassword(new BCryptPasswordEncoder().encode("password1"));
        when(userRepository.getUserByMail("user@example.com")).thenReturn(saved);
        when(userRepository.updatePassword(any())).thenReturn(1);

        PasswordChangeForm form = new PasswordChangeForm();
        form.setCurrentPassword(current);
        form.setNewPassword(newPassword);
        form.setNewPasswordConfirm(confirm);
        userService.changePassword(form, passwordLoginUser());
    }

    private void assertPasswordError(String message, String current, String newPassword, String confirm) {
        InvalidPasswordChangeInputException e = assertThrows(InvalidPasswordChangeInputException.class,
                () -> changePassword(current, newPassword, confirm));
        assertEquals(message, e.getMessage());
        verify(userRepository, never()).updatePassword(any());
    }

    @Test
    void 正しく入力すると新しいパスワードのハッシュで更新する() {
        changePassword("password1", "newpass12", "newpass12");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).updatePassword(captor.capture());
        assertEquals(1, captor.getValue().getId());
        assertTrue(new BCryptPasswordEncoder().matches("newpass12", captor.getValue().getPassword()));
    }

    @Test
    void 空か空白だけの欄があれば入力エラー() {
        String message = "すべての項目を入力してください。";
        for (String empty : new String[]{null, "", "   "}) {
            assertPasswordError(message, empty, "newpass12", "newpass12");
            assertPasswordError(message, "password1", empty, "newpass12");
            assertPasswordError(message, "password1", "newpass12", empty);
        }
    }

    @Test
    void 新しいパスワードの形式が違えば入力エラー() {
        for (String invalid : new String[]{"abcd123", "a".repeat(73), "abcd-1234", "ａｂｃｄ１２３４"}) {
            assertPasswordError("新しいパスワードは半角英数字8〜72文字で入力してください。", "password1", invalid, invalid);
        }
    }

    @Test
    void 確認用と違えば入力エラー() {
        assertPasswordError("新しいパスワードと確認用のパスワードが一致しません。", "password1", "newpass12", "newpass13");
    }

    @Test
    void 現在のパスワードが違えば入力エラー() {
        for (String wrong : new String[]{"wrongpass", "a".repeat(100)}) {
            assertPasswordError("現在のパスワードが正しくありません。", wrong, "newpass12", "newpass12");
        }
    }
}
