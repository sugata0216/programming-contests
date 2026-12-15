package com.example.programmingcontests.viewmodel;

import lombok.Data;

/**
 * 問題詳細(運営側)に出す、チェックリクエスト1件分の履歴。画面にそのまま出せる形で持つ。
 * 作るのは QuestionService(QuestionRequestHistoryDto から詰め替える)。
 */
@Data
public class QuestionRequestHistoryViewModel {
    /** 整形済みの送信日時。例「2026/12/16(水) 10:30」 */
    private String requestedAtText;
    private String description;
    /** 「確認待ち」「承認」「拒否」「保留」のどれか */
    private String statusLabel;
    /** 拒否の理由と修正依頼。なければ null */
    private String reviewReason;
    /** 結果を送信した管理者の名前。未送信なら null */
    private String reviewerName;
    /** 整形済みの、結果の送信日時。未送信なら null */
    private String reviewedAtText;
}
