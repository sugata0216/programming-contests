package com.example.programmingcontests.entity;

import com.example.programmingcontests.common.AppZone;
import lombok.Data;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
@Data
/** tournaments テーブルの1行(履歴一覧に必要な列だけ) */
public class Tournament {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy年M月d日(E)", Locale.JAPANESE);

    private Integer id;
    private String name;
    /** 開催開始時間(timestamptz の date 列) */
    private OffsetDateTime startAt;
    /** before / ongoing / after */
    private String status;
    /** 大会に付随するURL(画面のリンクに使う) */
    private String url;
    /** 結果が公開済みか(rankings.is_published が true の行があるか) */
    private boolean resultPublished;

    /** 画面表示用:例「2026年8月3日(月)」(日本時間) */
    public String getStartDateText() {
        return startAt.atZoneSameInstant(AppZone.JST).format(DATE_FORMAT);
    }

}