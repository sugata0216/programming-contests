package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/**
 * 大会詳細(大会運営・管理者側)の画面に渡す1件分。
 * 作るのは TournamentService(Tournament から詰め替える)。
 */
@Data
public class AdminTournamentDetailViewModel {
    private int id;
    private String name;
    /** 下書き・公開済み・開催中・終了 のどれか */
    private String statusLabel;
    /** 日本時間で整形した開始日時と終了予定時刻。例「2099/04/01(水) 10:00～12:00」 */
    private String periodText;
    /** 制限時間(分) */
    private int timeLimit;
    private String description;
    private String url;
    /** 利用者が大会詳細を開く URL */
    private String entryUrl;
    private List<TournamentQuestionViewModel> questions;
    /** 順位表の更新停止。例「する(終了の30分前 11:30 から)」。設定がなければ「しない」 */
    private String stopText;
    /** エントリーした人数 */
    private int participantCount;
    /** true なら開始日時を過ぎていて、開始できる(公開済みのときだけ使う) */
    private boolean startable;
    /** 画面を開いた時点の残り時間。例「残り約45分」。開催中でなければ null */
    private String remainingText;
}
