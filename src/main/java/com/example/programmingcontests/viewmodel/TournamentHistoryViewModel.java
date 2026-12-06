package com.example.programmingcontests.viewmodel;

import lombok.Data;

@Data
/**
 * 大会履歴一覧(利用者側)の画面に渡す1件分。
 * 画面にそのまま出せる形(整形済みの文字列)で持つ。
 * 作るのは HistoryService(TournamentHistoryDto から詰め替える)。
 */
public class TournamentHistoryViewModel {

    private final String name;
    private final String url;
    /** 整形済みの開催日。例「2026年8月3日(月)」 */
    private final String startDateText;
    private final boolean resultPublished;

    public TournamentHistoryViewModel(String name, String url, String startDateText, boolean resultPublished) {
        this.name = name;
        this.url = url;
        this.startDateText = startDateText;
        this.resultPublished = resultPublished;
    }

}