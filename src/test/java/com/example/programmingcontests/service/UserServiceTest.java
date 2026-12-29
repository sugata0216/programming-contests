package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.RoleCountDto;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidPasswordChangeInputException;
import com.example.programmingcontests.exception.InvalidRoleException;
import com.example.programmingcontests.exception.SelfRoleChangeException;
import com.example.programmingcontests.exception.UserNotFoundException;
import com.example.programmingcontests.form.PasswordChangeForm;
import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.viewmodel.UserPageViewModel;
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
        when(userRepository.countUsers("", "")).thenReturn(3);
        when(userRepository.countUsersByRole()).thenReturn(roleCount(1, 1, 1));
        when(userRepository.selectUsers("", "", 8, 0)).thenReturn(List.of(
                listUser(1, "a@example.com", "太郎", true, false),
                listUser(2, "b@example.com", "次郎", false, true),
                listUser(3, "c@example.com", "三郎", false, false)));

        List<UserViewModel> result = userService.getUserPage(null, null, 1, 1).getUsers();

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

    private RoleCountDto roleCount(int users, int organizers, int admins) {
        RoleCountDto count = new RoleCountDto();
        count.setUserCount(users);
        count.setOrganizerCount(organizers);
        count.setAdminCount(admins);
        return count;
    }

    @Test
    void 有効フラグが立つユーザーだけを認証済みにする() {
        User verified = listUser(1, "a@example.com", "太郎", false, false);
        verified.setActive(true);
        User unverified = listUser(2, "b@example.com", "次郎", false, false);
        when(userRepository.countUsers("", "")).thenReturn(2);
        when(userRepository.countUsersByRole()).thenReturn(roleCount(2, 0, 0));
        when(userRepository.selectUsers("", "", 8, 0)).thenReturn(List.of(verified, unverified));

        List<UserViewModel> result = userService.getUserPage("", "", 1, 9).getUsers();

        assertTrue(result.get(0).isMailVerified());
        assertFalse(result.get(1).isMailVerified());
    }

    @Test
    void 検索語の前後の空白を除きロールと合わせて絞り込む() {
        when(userRepository.countUsers("太郎", "organizer")).thenReturn(1);
        when(userRepository.countUsersByRole()).thenReturn(roleCount(10, 3, 2));
        when(userRepository.selectUsers("太郎", "organizer", 8, 0))
                .thenReturn(List.of(listUser(1, "a@example.com", "太郎", false, true)));

        UserPageViewModel result = userService.getUserPage(" 太郎　", "organizer", 1, 9);

        assertEquals(1, result.getUsers().size());
        assertEquals("太郎", result.getKeyword());
        assertEquals("organizer", result.getRoleFilter());
        // 人数は絞り込みに関係なく全体の人数
        assertEquals(10, result.getUserCount());
        assertEquals(3, result.getOrganizerCount());
        assertEquals(2, result.getAdminCount());
    }

    @Test
    void 知らないロールなら絞り込まない() {
        when(userRepository.countUsersByRole()).thenReturn(roleCount(0, 0, 0));

        assertEquals("", userService.getUserPage("", "teacher", 1, 9).getRoleFilter());

        verify(userRepository).selectUsers("", "", 8, 0);
    }

    @Test
    void 範囲外のページなら最初か最後のページにする() {
        when(userRepository.countUsers("", "")).thenReturn(33);
        when(userRepository.countUsersByRole()).thenReturn(roleCount(33, 0, 0));

        UserPageViewModel last = userService.getUserPage("", "", 99, 9);
        assertEquals(5, last.getCurrentPage());
        assertEquals(5, last.getTotalPages());
        assertEquals(List.of(3, 4, 5), last.getPageNumbers());
        verify(userRepository).selectUsers("", "", 8, 32);

        UserPageViewModel first = userService.getUserPage("", "", 0, 9);
        assertEquals(1, first.getCurrentPage());
        assertEquals(List.of(1, 2, 3), first.getPageNumbers());
        assertEquals(List.of(2, 3, 4), userService.getUserPage("", "", 3, 9).getPageNumbers());
    }

    @Test
    void 八人までは1ページで九人から2ページになる() {
        when(userRepository.countUsersByRole()).thenReturn(roleCount(9, 0, 0));

        when(userRepository.countUsers("", "")).thenReturn(8);
        assertEquals(1, userService.getUserPage("", "", 1, 9).getTotalPages());
        when(userRepository.countUsers("", "")).thenReturn(9);
        assertEquals(2, userService.getUserPage("", "", 1, 9).getTotalPages());
    }

    @Test
    void 該当者がいなくても1ページとする() {
        when(userRepository.countUsersByRole()).thenReturn(roleCount(1, 0, 0));

        UserPageViewModel result = userService.getUserPage("いない人", "", 1, 9);

        assertTrue(result.getUsers().isEmpty());
        assertEquals(1, result.getTotalPages());
        assertEquals(List.of(1), result.getPageNumbers());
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
