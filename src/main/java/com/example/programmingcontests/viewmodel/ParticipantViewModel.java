package com.example.programmingcontests.viewmodel;

import lombok.Data;

/**
 * 参加者一覧の画面に渡す1行分。
 * 作るのは EntryUserService(ParticipantDto から詰め替える)。
 */
@Data
public class ParticipantViewModel {
    /** 一覧全体での通し番号。2ページ目は9から始まる */
    private int no;
    private String name;
    private String mail;
    /** 日本時間で整形したエントリー日時。例「11/04 9:11」 */
    private String enteredAtText;
}
