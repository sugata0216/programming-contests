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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.IntStream;

@Service
public class UserService {
    private static final int PAGE_SIZE = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ユーザー管理画面の1ページ分。keyword は名前かメールアドレスの一部で、なければ絞り込まない。
    // roleFilter は、admin・organizer・user のどれでもなければ絞り込まない。page が範囲外なら、最初か最後のページを返す
    public UserPageViewModel getUserPage(String keyword, String roleFilter, int page, int loginUserId) {
        String searchKeyword = keyword == null ? "" : keyword.strip();
        String role = isRole(roleFilter) ? roleFilter : "";

        int matchedCount = userRepository.countUsers(searchKeyword, role);
        // 切り上げの割り算。0人でも1ページとする
        int totalPages = Math.max(1, (matchedCount + PAGE_SIZE - 1) / PAGE_SIZE);
        int currentPage = Math.max(1, Math.min(page, totalPages));
        List<User> users = userRepository.selectUsers(searchKeyword, role, PAGE_SIZE, (currentPage - 1) * PAGE_SIZE);
        RoleCountDto roleCount = userRepository.countUsersByRole();

        UserPageViewModel viewModel = new UserPageViewModel();
        viewModel.setUsers(toListViewModels(users, loginUserId));
        viewModel.setKeyword(searchKeyword);
        viewModel.setRoleFilter(role);
        viewModel.setUserCount(roleCount.getUserCount());
        viewModel.setOrganizerCount(roleCount.getOrganizerCount());
        viewModel.setAdminCount(roleCount.getAdminCount());
        viewModel.setCurrentPage(currentPage);
        viewModel.setTotalPages(totalPages);
        viewModel.setPageNumbers(pageNumbers(currentPage, totalPages));
        return viewModel;
    }

    // 今のページを中心に最大3つ。端のページでは寄せて3つにする
    private List<Integer> pageNumbers(int currentPage, int totalPages) {
        int first = Math.max(1, Math.min(currentPage - 1, totalPages - 2));
        int last = Math.min(totalPages, first + 2);
        return IntStream.rangeClosed(first, last).boxed().toList();
    }

    private boolean isRole(String role) {
        return "user".equals(role) || "organizer".equals(role) || "admin".equals(role);
    }

    // loginUserId は、本人の行に self = true の印を付けるためだけに使う
    private List<UserViewModel> toListViewModels(List<User> users, int loginUserId) {
        return users.stream().map(user -> {
            UserViewModel viewModel = new UserViewModel();
            viewModel.setId(user.getId());
            viewModel.setMail(user.getMail());
            viewModel.setName(user.getName());
            String role = user.isAdmin() ? "ADMIN" : user.isOrganizer() ? "ORGANIZER" : "USER";
            viewModel.setRole(role);
            viewModel.setRoleLabel(toRoleLabel(role));
            viewModel.setSelf(user.getId() == loginUserId);
            viewModel.setMailVerified(user.isActive());
            return viewModel;
        }).toList();
    }

    // ロールは3つから1つ。管理者と大会運営は兼ねない
    // loginUserId はログイン中のユーザー（操作している管理者）の ID
    public void changeRole(int userId, UserRoleForm form, int loginUserId) {
        String role = form.getRole();
        if (role == null || role.isBlank()) {
            throw new InvalidRoleException("ロールを選んでください。");
        }
        if (!isRole(role)) {
            throw new InvalidRoleException("ロールの値が正しくありません。");
        }
        if (userId == loginUserId) {
            throw new SelfRoleChangeException("自分自身のロールは変更できません。");
        }

        User user = new User();
        user.setId(userId);
        user.setAdmin(role.equals("admin"));
        user.setOrganizer(role.equals("organizer"));

        if (userRepository.updateRole(user) == 0) {
            throw new UserNotFoundException("ユーザーが見つかりません。");
        }
    }

    @Transactional
    public void changePassword(PasswordChangeForm form, LoginUserDetails loginUser) {
        String currentPassword = form.getCurrentPassword();
        String newPassword = form.getNewPassword();
        String newPasswordConfirm = form.getNewPasswordConfirm();

        if (currentPassword == null || currentPassword.isBlank()
                || newPassword == null || newPassword.isBlank()
                || newPasswordConfirm == null || newPasswordConfirm.isBlank()) {
            throw new InvalidPasswordChangeInputException("すべての項目を入力してください。");
        }
        // bcrypt が扱えるのは72バイトまでなので、新規登録と同じく72文字を上限にする
        if (!newPassword.matches("[A-Za-z0-9]{8,72}")) {
            throw new InvalidPasswordChangeInputException("新しいパスワードは半角英数字8〜72文字で入力してください。");
        }
        if (!newPassword.equals(newPasswordConfirm)) {
            throw new InvalidPasswordChangeInputException("新しいパスワードと確認用のパスワードが一致しません。");
        }
        // loginUser のハッシュはログイン直後に消されているので、DB から読み直して照合する
        User savedUser = userRepository.getUserByMail(loginUser.getMail());
        if (!passwordEncoder.matches(currentPassword, savedUser.getPassword())) {
            throw new InvalidPasswordChangeInputException("現在のパスワードが正しくありません。");
        }

        User user = new User();
        user.setId(loginUser.getId());
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.updatePassword(user);
    }

    // ヘッダーに表示するための値に詰め替える
    public UserViewModel toViewModel(LoginUserDetails loginUser) {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName(loginUser.getName());
        viewModel.setRole(loginUser.getRole());
        viewModel.setRoleLabel(toRoleLabel(loginUser.getRole()));
        return viewModel;
    }

    private String toRoleLabel(String role) {
        return switch (role) {
            case "ADMIN" -> "管理者";
            case "ORGANIZER" -> "大会運営";
            default -> "利用者";
        };
    }

    /** 今年度分のメール認証が済んでいるか（is_active が true なら済み）。ログイン時の情報は古いので、DB から読み直す */
    public boolean isMailVerified(LoginUserDetails loginUser) {
        User user = userRepository.getUserByMail(loginUser.getMail());
        return user != null && user.isActive();
    }

    /** 利用者のメール認証を、全員やり直しにする(年度の始まりに呼ぶ)。戻した人数を返す */
    @Transactional
    public int resetMailVerification() {
        return userRepository.deactivateGeneralUsers();
    }
}
