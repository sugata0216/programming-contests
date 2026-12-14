package com.example.programmingcontests.form;

import lombok.Data;

// パスワード再設定の画面の入力。token はメールの URL に入っていたトークン
@Data
public class PasswordResetForm {
    private String token;
    private String newPassword;
    private String newPasswordConfirm;
}
