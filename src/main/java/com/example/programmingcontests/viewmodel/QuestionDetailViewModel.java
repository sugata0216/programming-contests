package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/** 問題詳細(運営側)の画面に渡す値。作るのは RequestService。 */
@Data
public class QuestionDetailViewModel {
    private int id;
    private String name;
    /** チェックリクエストの履歴(新しい順)。送ったことがなければ空 */
    private List<QuestionRequestHistoryViewModel> requestHistory;
}
