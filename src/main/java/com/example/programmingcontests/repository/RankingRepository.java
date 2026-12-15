package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.mapper.RankingMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RankingRepository {
    private final RankingMapper rankingMapper;

    public RankingRepository(RankingMapper rankingMapper) {
        this.rankingMapper = rankingMapper;
    }

    /** 対象の大会すべての順位表を計算し直し、追加か更新をした行数を返す */
    public int updateRankings() {
        return rankingMapper.updateRankings();
    }

    /** 大会の結果が公開済みか */
    public boolean existsPublishedRanking(int tournamentId) {
        return rankingMapper.existsPublishedRanking(tournamentId);
    }

    /** 大会に、提出済みで得点がまだ決まっていない解答があるか */
    public boolean existsUnscoredAnswer(int tournamentId) {
        return rankingMapper.existsUnscoredAnswer(tournamentId);
    }

    /** 大会の順位表の全行を公開済みにし、更新した件数を返す */
    public int publishRankings(int tournamentId) {
        return rankingMapper.publishRankings(tournamentId);
    }

    /** 更新停止の時刻の時点の順位表。更新停止を設定していない大会では空 */
    public List<RankingDto> selectFrozenRankings(int tournamentId) {
        return rankingMapper.selectFrozenRankings(tournamentId);
    }
}
