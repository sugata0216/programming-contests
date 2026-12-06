package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.TournamentHistoryDto;
import java.time.OffsetDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TournamentMapper {

    /**
     * 大会履歴一覧(利用者側)用。終了した大会を、開催開始が新しい順に返す。
     * 結果が未公開の大会も含める(画面側でグレーアウトする)。
     * result_published は、その大会のランキングに「公開済み」の行があるかどうか。
     * keyword は null にせず、絞り込まない場合は "" を渡す(部分一致)。
     * start_at・result_published は、設定 map-underscore-to-camel-case=true で
     * startAt・resultPublished に入る。
     */
    @Select("""
            SELECT t.name,
                   t.url,
                   t.date AS start_at,
                   EXISTS (SELECT 1 FROM rankings r
                           WHERE r.tournament_id = t.id
                             AND r.is_published = true) AS result_published
            FROM tournaments t
            WHERE t.is_published = true
              AND t.is_deleted = false
              AND t.status = 'after'
              AND t.date >= #{from}
              AND t.date < #{to}
              AND t.name LIKE CONCAT('%', #{keyword}, '%')
            ORDER BY t.date DESC
            """)
    List<TournamentHistoryDto> selectHistory(@Param("from") OffsetDateTime from,
                                             @Param("to") OffsetDateTime to,
                                             @Param("keyword") String keyword);
}