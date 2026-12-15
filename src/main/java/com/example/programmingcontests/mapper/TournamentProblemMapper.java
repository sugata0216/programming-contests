package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.TournamentProblemDto;
import com.example.programmingcontests.entity.Difficulty;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TournamentProblemMapper {

    // 大会の出題順に問題を取得し、利用者の提出状況も返す
    @Select("""
            SELECT q.id AS question_id,
                   ql.question_order,
                   q.name AS question_name,
                   d.name AS difficulty_name,
                   d.estimated_duration,
                   (uq.submitted_at IS NOT NULL) AS submitted
            FROM question_list ql
            JOIN questions q ON q.id = ql.question_id
            JOIN difficulty d ON d.id = q.difficulty
            LEFT JOIN users_questions uq
                   ON uq.tournament_id = ql.tournament_id
                  AND uq.question_id = q.id
                  AND uq.user_id = #{userId}
            WHERE ql.tournament_id = #{tournamentId}
              AND q.is_deleted = false
            ORDER BY ql.question_order
            """)
    List<TournamentProblemDto> selectProblems(
            @Param("tournamentId") int tournamentId,
            @Param("userId") int userId);

    // 推奨回答時間の表示用に難易度をすべて取得する
    @Select("""
            SELECT id, name, estimated_duration
            FROM difficulty
            ORDER BY id
            """)
    List<Difficulty> selectAllDifficulties();
}