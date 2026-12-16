package com.example.programmingcontests.viewmodel;

import java.util.List;
import lombok.Data;

/**
 * 大会履歴詳細(運営側)の画面に渡す値。画面にそのまま出せる形で持つ。
 * 作るのは HistoryService(TournamentHistoryDetailDto などから詰め替える)。
 */
@Data
public class TournamentHistoryDetailViewModel {
    /** 大会の id。結果の公開の送信先に使う */
    private int id;
    private String name;
    /** 整形済みの開催日時。例「2024/07/21(日) 13:00～15:30」 */
    private String dateText;
    private int participantCount;
    private boolean resultPublished;
    /** 10位以内の順位(同点があれば11行以上) */
    private List<RankingViewModel> rankings;
    /** 出題した問題(出題順) */
    private List<TournamentQuestionViewModel> questions;
    // TournamentHistoryDetailViewModel に追加（運営側では null のまま）
    /** ログイン中の利用者自身の順位。エントリーしていない、または順位がなければ null */
    private RankingViewModel myRanking;
}
