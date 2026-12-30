package com.example.programmingcontests.dto;

import lombok.Data;

/** ロール別のユーザー数 */
@Data
public class RoleCountDto {
    private int userCount;
    private int organizerCount;
    private int adminCount;
}
