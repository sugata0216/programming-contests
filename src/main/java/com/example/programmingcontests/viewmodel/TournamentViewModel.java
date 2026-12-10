package com.example.programmingcontests.viewmodel;

import lombok.Data;

/**
 * 大会一覧(大会運営・管理者側)の画面に渡す1件分。
 * 作るのは TournamentService(Tournament から詰め替える)。
 */
@Data
public class TournamentViewModel {
    private int id;
    private String name;
    /** 日本時間で整形した開始日時。例「2099/04/01 10:00」 */
    private String startAtText;
    /** 制限時間(分) */
    private int timeLimit;
    private String url;
    /** 下書き・公開済み・開催中・終了 のどれか */
    private String statusLabel;
    /** true なら下書きで、編集できる */
    private boolean editable;
}
