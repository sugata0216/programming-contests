package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/**
 * 問題一覧(運営側)の「未承認」の区切り1つ分。結果が未送信のものはリクエストごとに、送信済みのものは1つにまとめる。
 * 作るのは QuestionService。
 */
@Data
public class RequestedQuestionGroupViewModel {
    private String title;
    /** リクエストの説明。未送信のリクエストだけ */
    private String description;
    /** 結果を送信するリクエストの id。送信の対象でないときと、管理者以外には null */
    private Integer sendRequestId;
    /** 許可か拒否を決めていない問題の数。sendRequestId があるときだけ使う */
    private int remainingCount;
    private List<QuestionListItemViewModel> questions;
}
