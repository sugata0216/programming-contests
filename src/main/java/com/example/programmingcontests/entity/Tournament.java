package com.example.programmingcontests.entity;

import lombok.Data;

import java.time.OffsetDateTime;
@Data
/**
 * tournaments テーブルの1行。
 * テーブルにある列だけを持つ(画面用の値や、計算した値は入れない)。
 * 列名のスネークケースは、設定 map-underscore-to-camel-case=true でキャメルケースに対応する。
 * is_published / is_deleted は、列名と対応させるため、フィールド名を isPublished / isDeleted にしている。
 */
public class Tournament {

    private Integer id;                     // id                  大会ID
    private String name;                    // name                大会名
    private OffsetDateTime date;            // date                開催開始時間
    private String description;             // description         概要
    private Integer timeLimit;              // time_limit          制限時間(分)
    private Integer stopRemainingTime;      // stop_remaining_time 一時停止する残り時間(分)。null あり
    private String status;                  // status              before / ongoing / after
    private String url;                     // url                 大会に付随するURL
    private OffsetDateTime createdAt;       // created_at          作成日時
    private OffsetDateTime updatedAt;       // updated_at          更新日時。null あり
    private Boolean isPublished;            // is_published        公開されているか否か
    private Boolean isDeleted;              // is_deleted          削除されたか否か

}