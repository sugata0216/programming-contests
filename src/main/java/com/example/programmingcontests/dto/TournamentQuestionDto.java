package com.example.programmingcontests.dto;

import lombok.Data;

/** 大会で出題した問題の1件。TournamentMapper.selectTournamentQuestions の結果を受ける */
@Data
public class TournamentQuestionDto {
    /** 出題順(question_list.question_order) */
    private int questionOrder;
    /** 問題の id(questions.id) */
    private int id;
    /** 問題名(questions.name) */
    private String name;
    /** 難易度の名前(difficulty.name) */
    private String difficultyName;
    /** 問題文(questions.statement)。利用者側の詳細のポップアップに出す */
    private String statement;
    /** 承認済みか(questions.is_approved) */
    private boolean approved;
    /** 削除済みか(questions.is_deleted) */
    private boolean deleted;
}
