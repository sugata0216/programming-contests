package com.example.programmingcontests.dto;

import lombok.Data;

import java.time.OffsetDateTime;
@Data
/**
 * 大会履歴一覧(利用者側)の1件分。
 * TournamentMapper.selectHistory の結果を、そのまま受けるだけのクラス。
 * 表示のための加工(日付の整形など)は、ここでは行わず、Service で ViewModel に詰め替えるときに行う。
 */
public class TournamentHistoryDto {

    /** 大会名(tournaments.name) */
    private String name;
    /** 大会に付随するURL(tournaments.url)。詳細へのリンクに使う */
    private String url;
    /** 開催開始時間(tournaments.date)。SQL で date AS start_at としている */
    private OffsetDateTime startAt;
    /** 結果が公開済みか。rankings.is_published が true の行があるか(SQLで計算) */
    private boolean resultPublished;

}