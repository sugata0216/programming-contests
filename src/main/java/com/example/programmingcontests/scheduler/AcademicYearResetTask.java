package com.example.programmingcontests.scheduler;

import com.example.programmingcontests.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 年度の始まり(4月1日 0時・日本時間)に、利用者のメール認証をやり直しにする */
@Component
public class AcademicYearResetTask {
    private static final Logger log = LoggerFactory.getLogger(AcademicYearResetTask.class);

    private final UserService userService;

    public AcademicYearResetTask(UserService userService) {
        this.userService = userService;
    }

    // cron は「秒 分 時 日 月 曜日」。動作確認のとき、設定ファイルで短い間隔に変えられる
    @Scheduled(cron = "${app.academic-year-reset-cron:0 0 0 1 4 *}", zone = "Asia/Tokyo")
    public void resetMailVerification() {
        int count = userService.resetMailVerification();
        log.info("年度の切り替え: {} 人のメール認証をやり直しにしました", count);
    }
}