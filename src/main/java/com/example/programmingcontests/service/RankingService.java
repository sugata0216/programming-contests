package com.example.programmingcontests.service;

import com.example.programmingcontests.repository.RankingRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class RankingService {
    private final RankingRepository rankingRepository;

    public RankingService(RankingRepository rankingRepository) {
        this.rankingRepository = rankingRepository;
    }

    // 順位表を計算し直す。更新停止と最終結果の扱いは SQL の条件で決まる。
    // 画面からは呼ばず、大会を終了にする処理と同じ間隔で自動で実行する
    @Scheduled(cron = "${tournament.finish-cron}")
    public void updateRankings() {
        rankingRepository.updateRankings();
    }
}
