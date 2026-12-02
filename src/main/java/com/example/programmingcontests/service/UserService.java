package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidRoleException;
import com.example.programmingcontests.exception.SelfRoleChangeException;
import com.example.programmingcontests.exception.UserNotFoundException;
import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> getAllUsers() {
        return userRepository.getAllUsers();
    }

    public User getUserByMail(String mail) {
        if (mail == null) {
            throw new UserNotFoundException("ユーザーが見つかりません。");
        }
        User user = userRepository.getUserByMail(mail.strip());
        if (user == null) {
            throw new UserNotFoundException("ユーザーが見つかりません。");
        }
        return user;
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

    // ヘッダーに表示するための値に詰め替える
    public UserViewModel toViewModel(LoginUserDetails loginUser) {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName(loginUser.getName());
        viewModel.setRole(loginUser.getRole());
        switch (loginUser.getRole()) {
            case "ADMIN" -> viewModel.setRoleLabel("管理者");
            case "ORGANIZER" -> viewModel.setRoleLabel("大会運営");
            default -> viewModel.setRoleLabel("利用者");
        }
        return viewModel;
    }
}
