package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/** スコアボードの画面と、自動更新の API で返す値。作るのは RankingService */
@Data
public class ScoreboardViewModel {
    private int tournamentId;
    private String tournamentName;
    /** 大会の終了時刻までの秒数。過ぎていれば 0 */
    private long remainingSeconds;
    /** 順位が更新されている間だけ true。更新停止中と、終了したあとは false */
    private boolean autoUpdating;
    /** 最終結果が公開済みか。true ならもう順位は変わらない */
    private boolean resultPublished;
    /** 更新の状態の見出し。例「自動更新中」 */
    private String statusLabel;
    /** 更新の状態の説明 */
    private String statusText;
    /** 10位以内の順位。10位が同点なら11件以上になる */
    private List<RankingViewModel> rankings;
}
