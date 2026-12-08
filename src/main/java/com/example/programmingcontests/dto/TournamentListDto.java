package com.example.programmingcontests.dto;

import lombok.Data;

import java.time.OffsetDateTime;
@Data
/**
 * TOPページ(大会一覧)の1件分。
 * TournamentMapper.selectActive の結果を、そのまま受けるだけのクラス。
 */
public class TournamentListDto {

    /** 大会名(tournaments.name) */
    private String name;
    /** 大会に付随するURL(tournaments.url)。詳細へのリンクに使う */
    private String url;
    /** 開催開始時間(tournaments.date)。SQL で date AS start_at としている */
    private OffsetDateTime startAt;
    /** 開催ステータス(tournaments.status)。before / ongoing */
    private String status;
    /** ログイン中のユーザーが、この大会に出場登録済みか(entry_users に行があるか。SQLで計算) */
    private boolean entered;

}