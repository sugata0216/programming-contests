package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentResultNotPublishableException;
import com.example.programmingcontests.repository.RankingRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RankingService {
    private final RankingRepository rankingRepository;
    private final TournamentRepository tournamentRepository;

    public RankingService(RankingRepository rankingRepository, TournamentRepository tournamentRepository) {
        this.rankingRepository = rankingRepository;
        this.tournamentRepository = tournamentRepository;
    }

    // 順位表を計算し直す。更新停止と最終結果の扱いは SQL の条件で決まる。
    // 画面からは呼ばず、大会を終了にする処理と同じ間隔で自動で実行する
    @Scheduled(cron = "${tournament.finish-cron}")
    public void updateRankings() {
        rankingRepository.updateRankings();
    }

    // 終了した大会の最終結果を公開する。公開したあとは順位表を計算し直さないので、採点が全部済んでいることを確かめる。
    // 確認から更新まで大会の行をロックする。大会履歴詳細へ戻すために、大会の URL を返す
    @Transactional
    public String publishResult(int tournamentId) {
        Tournament tournament = tournamentRepository.selectTournamentByIdForUpdate(tournamentId);
        if (tournament == null) {
            throw new TournamentNotFoundException("大会が見つかりません");
        }
        if (!Boolean.TRUE.equals(tournament.getIsPublished()) || !"after".equals(tournament.getStatus())) {
            throw new TournamentResultNotPublishableException("結果を公開できるのは終了した大会だけです", tournament.getUrl());
        }
        if (rankingRepository.existsPublishedRanking(tournamentId)) {
            throw new TournamentResultNotPublishableException("結果はすでに公開されています", tournament.getUrl());
        }
        if (rankingRepository.existsUnscoredAnswer(tournamentId)) {
            throw new TournamentResultNotPublishableException(
                    "採点が終わっていない解答があります。採点が終わってから公開してください", tournament.getUrl());
        }
        // 定期の計算は10秒おきなので、直前に決まった得点がまだ順位表に入っていないことがある
        rankingRepository.updateRankings();
        if (rankingRepository.publishRankings(tournamentId) == 0) {
            throw new TournamentResultNotPublishableException(
                    "エントリーした利用者がいない大会の結果は公開できません", tournament.getUrl());
        }
        return tournament.getUrl();
    }
}
