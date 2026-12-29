package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/** 問題詳細(運営側)の画面に渡す値。作るのは QuestionService。 */
@Data
public class QuestionDetailViewModel {
    private int id;
    private String name;
    private String difficultyName;
    /** 目安時間(分) */
    private int estimatedDuration;
    /** 「下書き」「未承認（判定待ち）」「未承認（拒否）」「未承認（保留）」「承認済み」のどれか */
    private String statusLabel;
    private String statusDescription;
    /** ログイン中の人が編集できるか */
    private boolean editable;
    /** ログイン中の人が削除できるか */
    private boolean deletable;

    private String statement;
    private String explanationInput;
    private String explanationOutput;
    private List<SectionViewModel> sections = List.of();
    /** 備考。なければ null か空 */
    private String notes;
    /** 画像の名前と題名(登録した順)。中身は入れない */
    private List<QuestionImageViewModel> images = List.of();
    private List<TestcaseViewModel> testcases = List.of();
    private List<ModelAnswerViewModel> modelAnswers = List.of();

    /** チェックリクエストの履歴(新しい順)。送ったことがなければ空 */
    private List<QuestionRequestHistoryViewModel> requestHistory = List.of();

    /** 判定を保存する先のリクエスト。判定できるとき(管理者で、結果が未送信のとき)だけ入れ、ほかは null */
    private Integer reviewRequestId;
    /** 保存済みの判断。「許可」「拒否」のどちらか。まだ判断していなければ null */
    private String reviewDecisionLabel;
    /** 保存済みの拒否の理由。なければ null */
    private String reviewReason;
}
