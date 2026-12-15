package com.example.programmingcontests.dto;

import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class UserQuestionAnswerDto {
    private String answer;
    private Integer languageId;
    private OffsetDateTime submittedAt;
}