package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class User {
    private int id;
    private String mail;
    private String name;
    private String password;
    private boolean isAdmin;
    private boolean isOrganizer;
    private boolean isActive;
    private OffsetDateTime authenticatedAt;
    private OffsetDateTime createdAt;
}
