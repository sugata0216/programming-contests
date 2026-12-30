package com.example.programmingcontests.viewmodel;

import lombok.Data;

/** 問題一覧(運営側)に出す、問題を使う大会1件分。作るのは QuestionService。 */
@Data
public class QuestionTournamentViewModel {
    private int id;
    private String name;
    /** 「下書き」「公開済み」「開催中」「終了」のどれか */
    private String statusLabel;
}
