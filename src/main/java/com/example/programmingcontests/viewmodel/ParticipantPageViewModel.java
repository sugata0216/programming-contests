package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/**
 * 参加者一覧の画面に渡す1ページ分。
 * 作るのは EntryUserService。
 */
@Data
public class ParticipantPageViewModel {
    private int tournamentId;
    private String tournamentName;
    /** エントリーした全員の人数 */
    private int totalCount;
    private List<ParticipantViewModel> participants;
    private int currentPage;
    /** 0人でも1 */
    private int totalPages;
    /** ページ送りに出す番号(最大3つ) */
    private List<Integer> pageNumbers;
}
