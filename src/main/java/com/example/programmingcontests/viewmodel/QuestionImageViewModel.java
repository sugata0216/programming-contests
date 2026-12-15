package com.example.programmingcontests.viewmodel;

import lombok.Data;

/** 画像の配信では mimetype と content を、問題詳細の一覧では name と title を入れる。 */
@Data
public class QuestionImageViewModel {
    /** 画像の URL に使う名前(UUID) */
    private String name;
    /** 登録したときのファイル名 */
    private String title;
    private String mimetype;
    private byte[] content;
}
