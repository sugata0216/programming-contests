package com.example.programmingcontests.dto;

import java.time.OffsetDateTime;
import lombok.Data;

/**
 * 大会履歴詳細(運営側)の大会の情報。TournamentMapper.selectHistoryDetail の結果を受ける。
 * 表示のための加工は、Service で ViewModel に詰め替えるときに行う。
 */
@Data
public class TournamentHistoryDetailDto {
    /** 大会の id(順位と出題した問題を読むのに使う) */
    private int id;
    /** 大会名 */
    private String name;
    /** 開催開始時間(tournaments.date)。SQL で date AS start_at としている */
    private OffsetDateTime startAt;
    /** 制限時間(分) */
    private int timeLimit;
    /** 参加者数(entry_users の件数) */
    private int participantCount;
    /** 結果が公開済みか。rankings.is_published が true の行があるか */
    private boolean resultPublished;
}
