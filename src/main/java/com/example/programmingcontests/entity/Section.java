package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class Section {
    private int id;
    private int questionId;
    private String name;
    private String content;
    private int displayOrder;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
