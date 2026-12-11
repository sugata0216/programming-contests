package com.example.programmingcontests.entity;

import lombok.Data;
import java.time.OffsetDateTime;

@Data
public class EmailVerificationToken {
    private int id;
    private String email;
    private String tokenHash;
    private OffsetDateTime expiresAt;
    private OffsetDateTime usedAt;
    private OffsetDateTime createdAt;
}