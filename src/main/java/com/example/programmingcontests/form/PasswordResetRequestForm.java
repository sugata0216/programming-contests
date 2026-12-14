package com.example.programmingcontests.form;

import lombok.Data;

// パスワード再設定の申請の画面の入力
@Data
public class PasswordResetRequestForm {
    private String email;
}
