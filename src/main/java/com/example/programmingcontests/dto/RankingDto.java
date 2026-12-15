package com.example.programmingcontests.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 大会の順位の1行。TournamentMapper.selectTopRankings と RankingMapper.selectFrozenRankings の結果を受ける */
@Data
public class RankingDto {
    /** 順位。同点は同じ順位で、次の順位は飛ぶ(1, 1, 3) */
    private int rank;
    /** ユーザー名(users.name) */
    private String userName;
    /** 得点の合計 */
    private BigDecimal score;
}
