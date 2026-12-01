package com.example.programmingcontests.form;

import lombok.Data;

@Data
public class UserRoleForm {
    // "user"（利用者）、"organizer"（大会運営）、"admin"（管理者）のどれか
    private String role;
}
