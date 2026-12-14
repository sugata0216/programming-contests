package com.example.programmingcontests.dto;

import lombok.Data;

/** 大会の順位の1行。TournamentMapper.selectTopRankings の結果を受ける */
@Data
public class RankingDto {
    /** 順位。同点は同じ順位で、次の順位は飛ぶ(1, 1, 3) */
    private int rank;
    /** ユーザー名(users.name) */
    private String userName;
    /** スコア(rankings.score) */
    private int score;
}
