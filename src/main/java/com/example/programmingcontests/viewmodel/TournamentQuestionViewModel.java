package com.example.programmingcontests.viewmodel;

import lombok.Data;

/** 大会履歴詳細の、出題した問題の1件。作るのは HistoryService */
@Data
public class TournamentQuestionViewModel {
    /** 「問N」の N。出題順に1から数える */
    private int number;
    private int id;
    private String name;
    private String difficultyName;
    /** 難易度のクラス(beginner など)。当てはまらなければ空 */
    private String difficultyClass;
    /** 問題文。利用者側のポップアップに出す */
    private String statement;
    /** 運営側の問題詳細へのリンクを付けるか。承認済みで、削除されていない問題だけ true */
    private boolean linkable;
}
