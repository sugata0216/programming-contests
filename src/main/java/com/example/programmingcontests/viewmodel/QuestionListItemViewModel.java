package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/** 問題一覧(運営側)の1行分。作るのは QuestionService。 */
@Data
public class QuestionListItemViewModel {
    private int id;
    private String name;
    /** 管理用の名称。なければ null */
    private String managementName;
    /** 作成者の名前 */
    private String createdUserName;
    private String difficultyName;
    /** 問題文の先頭。承認済みのタブだけ */
    private String statementSummary;
    /** 問題を使う大会(開催日時の新しい順)。なければ空。承認済みのタブだけ */
    private List<QuestionTournamentViewModel> tournaments = List.of();
    /** ログイン中の人が編集できるか。承認済みと仮保存のタブだけ */
    private boolean editable;
    /** ログイン中の人が削除できるか。承認済みと仮保存のタブだけ */
    private boolean deletable;
    /** 「判定待ち」「許可」「拒否」「保留」のどれか。未承認のタブだけ */
    private String statusLabel;
    /** 拒否の理由と修正依頼。なければ null。未承認のタブだけ */
    private String reviewReason;
}
