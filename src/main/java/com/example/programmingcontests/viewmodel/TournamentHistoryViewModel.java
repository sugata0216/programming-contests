package com.example.programmingcontests.viewmodel;

import lombok.Data;

@Data
/**
 * 大会履歴一覧(利用者側)の画面に渡す1件分。
 * 画面にそのまま出せる形(整形済みの文字列)で持つ。
 * 作るのは HistoryService(TournamentHistoryDto から詰め替える)。
 */
public class TournamentHistoryViewModel {

    private String name;
    private String url;
    /** 整形済みの開催日。例「2026年8月3日(月)」 */
    private String startDateText;
    private boolean resultPublished;

}