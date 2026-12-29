package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.ScoreboardNotAvailableException;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentResultNotPublishableException;
import com.example.programmingcontests.repository.RankingRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.ScoreboardViewModel;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class RankingService {
    private static final int SCOREBOARD_MAX_RANK = 10;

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

    // スコアボードに出す値を返す。大会がないか、始まっていなければ ScoreboardNotAvailableException
    public ScoreboardViewModel getScoreboard(int tournamentId) {
        return getScoreboard(tournamentId, OffsetDateTime.now());
    }

    ScoreboardViewModel getScoreboard(int tournamentId, OffsetDateTime now) {
        Tournament tournament = tournamentRepository.selectTournamentById(tournamentId);
        if (tournament == null) {
            throw new ScoreboardNotAvailableException("大会が見つかりません");
        }
        if ("before".equals(tournament.getStatus())) {
            throw new ScoreboardNotAvailableException("スコアボードは大会の開始後に開けます");
        }
        OffsetDateTime end = tournament.getDate().plusMinutes(tournament.getTimeLimit());
        Integer stopRemainingTime = tournament.getStopRemainingTime();
        boolean finished = "after".equals(tournament.getStatus());
        boolean published = finished && rankingRepository.existsPublishedRanking(tournamentId);
        // 更新停止の時刻を過ぎたら、終了したあとも、結果を公開するまで停止時点の順位を出す
        boolean frozen = !published && stopRemainingTime != null
                && (finished || !now.isBefore(end.minusMinutes(stopRemainingTime)));

        ScoreboardViewModel scoreboard = new ScoreboardViewModel();
        scoreboard.setTournamentId(tournamentId);
        scoreboard.setTournamentName(tournament.getName());
        scoreboard.setRemainingSeconds(finished ? 0 : Math.max(0, Duration.between(now, end).toSeconds()));
        scoreboard.setAutoUpdating(!finished && !frozen);
        scoreboard.setResultPublished(published);
        if (published) {
            scoreboard.setStatusLabel("最終結果");
            scoreboard.setStatusText("大会運営が公開した最終結果を表示しています。");
        } else if (finished) {
            scoreboard.setStatusLabel("大会終了");
            scoreboard.setStatusText("最終結果は、大会運営の確認後に公開されます。");
        } else if (frozen) {
            scoreboard.setStatusLabel("自動更新停止中");
            scoreboard.setStatusText("停止時点の順位を表示しています。最終順位は大会終了後のお楽しみです。");
        } else {
            scoreboard.setStatusLabel("自動更新中");
            scoreboard.setStatusText("提出があるたびに順位が更新されます。");
        }
        // 停止時点の順位表は全員分が返るので、10位以内に絞る
        List<RankingDto> rankings = frozen
                ? rankingRepository.selectFrozenRankings(tournamentId)
                : tournamentRepository.findTopRankings(tournamentId);
        scoreboard.setRankings(rankings.stream()
                .filter(ranking -> ranking.getRank() <= SCOREBOARD_MAX_RANK)
                .map(HistoryService::toViewModel).toList());
        return scoreboard;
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
