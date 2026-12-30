package com.example.programmingcontests.viewmodel;

import lombok.Data;

import java.util.List;

/**
 * ユーザー管理画面に渡す1ページ分。
 * 作るのは UserService。
 */
@Data
public class UserPageViewModel {
    private List<UserViewModel> users;
    /** 検索語。絞り込んでいなければ空文字 */
    private String keyword;
    /** 絞り込むロール(user / organizer / admin)。絞り込んでいなければ空文字 */
    private String roleFilter;
    /** ロール別の人数。絞り込みに関係なく全体の人数 */
    private int userCount;
    private int organizerCount;
    private int adminCount;
    private int currentPage;
    /** 0人でも1 */
    private int totalPages;
    /** ページ送りに出す番号(最大3つ) */
    private List<Integer> pageNumbers;
}
