package com.example.programmingcontests.viewmodel;

import lombok.Data;

@Data
/**
 * TOPページ(大会一覧)の画面に渡す1件分。
 * 作るのは TournamentListService(TournamentListDto から詰め替える)。
 */
public class TournamentListViewModel {

    private String name;
    private String url;
    /** 整形済みの開催日。例「2026年8月3日(月)」 */
    private String startDateText;
    /** true なら開催中、false なら開催予定 */
    private boolean ongoing;
    /** true なら「参加予定」のバッジを出す */
    private boolean entered;

}