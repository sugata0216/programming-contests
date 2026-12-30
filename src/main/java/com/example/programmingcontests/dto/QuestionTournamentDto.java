package com.example.programmingcontests.dto;

import lombok.Data;

/** 問題と、その問題を使う大会の組。QuestionService が問題ごとに分けて ViewModel に詰め替える。 */
@Data
public class QuestionTournamentDto {
    private int questionId;
    private int tournamentId;
    private String tournamentName;
    /** tournaments.status（before / ongoing / after） */
    private String status;
    /** 大会を公開済みか。tournaments.is_published */
    private boolean published;
}
