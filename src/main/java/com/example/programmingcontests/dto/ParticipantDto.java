package com.example.programmingcontests.dto;

import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 大会にエントリーした利用者の1人分。
 * EntryUserMapper.selectParticipants の結果を受けるクラス。
 */
@Data
public class ParticipantDto {
    private String name;
    private String mail;
    /** エントリーした日時(entry_users.created_at) */
    private OffsetDateTime enteredAt;
}
