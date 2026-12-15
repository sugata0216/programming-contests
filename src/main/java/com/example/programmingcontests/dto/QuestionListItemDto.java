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
    private String difficultyName;
    /** 問題文の先頭。承認済みのタブだけ */
    private String statementSummary;
    /** 最新のリクエストの request_questions.question_status。未承認のタブだけ */
    private String questionStatus;
    /** 最新のリクエストの拒否の理由(なければ null)。未承認のタブだけ */
    private String reviewReason;
    /** 最新のリクエストの結果の送信日時(未送信なら null)。未承認のタブだけ */
    private OffsetDateTime reviewedAt;
}
