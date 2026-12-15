package com.example.programmingcontests.viewmodel;

import lombok.Data;

/** 大会履歴詳細のランキングの1行。作るのは HistoryService */
@Data
public class RankingViewModel {
    private int rank;
    private String userName;
    /** 3桁区切りのスコア。小数があるときだけ小数第1位まで出す。例「1,400」「49.5」 */
    private String scoreText;
    /** 行に足すクラス。1〜3位は rank-first・rank-second・rank-third、ほかは空 */
    private String itemClass;
    /** 順位の数字に足すクラス。1〜3位は first・second・third、ほかは空 */
    private String numberClass;
    /** 王冠を出すか(1位だけ) */
    private boolean crown;
}
