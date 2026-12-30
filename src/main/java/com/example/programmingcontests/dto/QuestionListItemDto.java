package com.example.programmingcontests.dto;

import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 問題一覧(運営側)の1行分。タブごとの SQL(QuestionMapper)が、そのタブで使う値だけを入れる。
 * QuestionService が ViewModel に詰め替える。
 */
@Data
public class QuestionListItemDto {
    private int id;
    private String name;
    /** 管理用の名称。なければ null */
    private String managementName;
    /** 作成者の名前 */
    private String createdUserName;
    private String difficultyName;
    /** 問題文の先頭。承認済みのタブだけ */
    private String statementSummary;
    /** 作成者の users.id。承認済みと仮保存のタブだけ */
    private int createdUserId;
    /** 開催中・終了した大会の出題に入っているか。承認済みと仮保存のタブだけ */
    private boolean inStartedTournament;
    /** 開催前・開催中の大会(削除済みを除く)の出題に入っているか。承認済みのタブだけ */
    private boolean inUpcomingTournament;
    /** 最新のリクエストの request_questions.question_status。未承認のタブだけ */
    private String questionStatus;
    /** 最新のリクエストの拒否の理由(なければ null)。未承認のタブだけ */
    private String reviewReason;
    /** 最新のリクエストの結果の送信日時(未送信なら null)。未承認のタブだけ */
    private OffsetDateTime reviewedAt;
    /** 最新のリクエストの id(リクエストの記録がなければ null)。未承認のタブだけ */
    private Integer requestId;
    /** 最新のリクエストを送った日時。未承認のタブだけ */
    private OffsetDateTime requestedAt;
    /** 最新のリクエストの説明。未承認のタブだけ */
    private String requestDescription;
}
