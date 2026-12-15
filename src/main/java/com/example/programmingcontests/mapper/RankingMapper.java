package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.RankingDto;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface RankingMapper {
    /**
     * 対象の大会すべての順位表を計算し直し、追加か更新をした行数を返す。値が変わらない行は書き換えない。
     * 対象は、更新停止の時刻より前の開催中の大会と、結果が未公開の終了した大会。
     * 計算している間に公開された行も、ON CONFLICT の条件で除いて書き換えない。
     * エントリーした全員を入れ、得点は提出した問題の合計、問題数は全テストケースに正解した問題の数にする。
     * 定期の計算と結果の公開が同時に動いてもデッドロックしないように、行を書く順番を固定する。
     */
    @Insert("""
            INSERT INTO rankings (tournament_id, user_id, score, number_of_questions)
            SELECT e.tournament_id,
                   e.user_id,
                   COALESCE(SUM(uq.score), 0),
                   COUNT(uq.id) FILTER (
                       WHERE EXISTS (SELECT 1 FROM testcases tc WHERE tc.question_id = uq.question_id)
                         AND NOT EXISTS (SELECT 1
                                         FROM testcases tc
                                         LEFT JOIN submission_results sr
                                                ON sr.testcase_id = tc.id AND sr.users_question_id = uq.id
                                         WHERE tc.question_id = uq.question_id
                                           AND sr.status_id IS DISTINCT FROM 3))
            FROM tournaments t
            JOIN entry_users e ON e.tournament_id = t.id
            LEFT JOIN users_questions uq ON uq.tournament_id = e.tournament_id
                                        AND uq.user_id = e.user_id
                                        AND uq.submitted_at IS NOT NULL
            WHERE t.is_deleted = false
              AND ((t.status = 'ongoing'
                    AND (t.stop_remaining_time IS NULL
                         OR current_timestamp < t.date + make_interval(mins => t.time_limit - t.stop_remaining_time)))
                   OR (t.status = 'after'
                       AND NOT EXISTS (SELECT 1 FROM rankings r
                                       WHERE r.tournament_id = t.id AND r.is_published = true)))
            GROUP BY e.tournament_id, e.user_id
            ORDER BY e.tournament_id, e.user_id
            ON CONFLICT (tournament_id, user_id) DO UPDATE
            SET score = EXCLUDED.score,
                number_of_questions = EXCLUDED.number_of_questions,
                updated_at = current_timestamp
            WHERE rankings.is_published = false
              AND (rankings.score, rankings.number_of_questions)
                  IS DISTINCT FROM (EXCLUDED.score, EXCLUDED.number_of_questions)
            """)
    int updateRankings();

    // 大会の結果が公開済みか
    @Select("SELECT EXISTS (SELECT 1 FROM rankings WHERE tournament_id = #{tournamentId} AND is_published = true)")
    boolean existsPublishedRanking(int tournamentId);

    // 大会に、提出済みで得点がまだ決まっていない解答があるか
    @Select("SELECT EXISTS (SELECT 1 FROM users_questions WHERE tournament_id = #{tournamentId}"
            + " AND submitted_at IS NOT NULL AND score IS NULL)")
    boolean existsUnscoredAnswer(int tournamentId);

    // 大会の順位表の全行を公開済みにする。更新した件数を返す
    @Update("UPDATE rankings SET is_published = true, updated_at = current_timestamp"
            + " WHERE tournament_id = #{tournamentId} AND is_published = false")
    int publishRankings(int tournamentId);

    /**
     * 更新停止の時刻の時点の順位表を、エントリーした全員について返す。更新停止を設定していない大会では空になる。
     * 得点は、その時刻までに全テストケースの判定が済んだ問題の合計。rankings が最終結果に変わったあとも、同じ結果になる。
     * 同点は同じ順位にし、次の順位は飛ばす(RANK)。同点の中はユーザー名の順。
     */
    @Select("""
            SELECT RANK() OVER (ORDER BY COALESCE(SUM(uq.score), 0) DESC) AS rank,
                   u.name AS user_name,
                   COALESCE(SUM(uq.score), 0) AS score
            FROM tournaments t
            JOIN entry_users e ON e.tournament_id = t.id
            JOIN users u ON u.id = e.user_id
            LEFT JOIN users_questions uq
                   ON uq.tournament_id = e.tournament_id
                  AND uq.user_id = e.user_id
                  AND uq.submitted_at IS NOT NULL
                  AND NOT EXISTS (SELECT 1
                                  FROM testcases tc
                                  LEFT JOIN submission_results sr
                                         ON sr.testcase_id = tc.id AND sr.users_question_id = uq.id
                                  WHERE tc.question_id = uq.question_id
                                    AND (sr.judged_at IS NULL
                                         OR sr.judged_at > t.date
                                             + make_interval(mins => t.time_limit - t.stop_remaining_time)))
            WHERE t.id = #{tournamentId}
              AND t.stop_remaining_time IS NOT NULL
            GROUP BY u.id, u.name
            ORDER BY rank, u.name, u.id
            """)
    List<RankingDto> selectFrozenRankings(int tournamentId);
}
