package com.example.programmingcontests.form;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class TournamentForm {
    private String name;
    // datetime-local の値（例: 2099-04-01T10:00）
    private String date;
    // 数字でない値も入力エラーとして戻せるように文字列で受ける（stopRemainingTime も同じ）
    private String timeLimit;
    private String description;
    private String url;
    private String stopRemainingTime;
    // 出題する問題の id。プルダウンの値を画面の上から順に入れる。数字でない値も入力エラーとして戻せるように文字列で受ける
    private List<String> questionIds = new ArrayList<>();
}
