package com.example.programmingcontests.form;

import lombok.Data;

@Data
public class PasswordChangeForm {
    private String currentPassword;
    private String newPassword;
    // 入力ミスを防ぐため、新しいパスワードをもう一度入力してもらう
    private String newPasswordConfirm;
}
