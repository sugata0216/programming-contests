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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // 全ユーザーを一覧に表示するための値に詰め替える
    // loginUserId は絞り込みには使わず、本人の行に self = true の印を付けるためだけに使う
    public List<UserViewModel> getAllUserViewModels(int loginUserId) {
        return userRepository.getAllUsers().stream().map(user -> {
            UserViewModel viewModel = new UserViewModel();
            viewModel.setId(user.getId());
            viewModel.setMail(user.getMail());
            viewModel.setName(user.getName());
            String role = user.isAdmin() ? "ADMIN" : user.isOrganizer() ? "ORGANIZER" : "USER";
            viewModel.setRole(role);
            viewModel.setRoleLabel(toRoleLabel(role));
            viewModel.setSelf(user.getId() == loginUserId);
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
        if (!role.equals("user") && !role.equals("organizer") && !role.equals("admin")) {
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
