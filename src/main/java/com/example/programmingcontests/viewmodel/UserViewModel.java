package com.example.programmingcontests.viewmodel;

import lombok.Data;

@Data
public class UserViewModel {
    private int id;
    private String mail;
    private String name;
    private String role;
    private String roleLabel;
    private boolean self;
    /** 今年度分のメール認証が済んでいるか */
    private boolean mailVerified;
}
