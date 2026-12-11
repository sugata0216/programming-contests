package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.ParticipantDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface EntryUserMapper {

    // 大会にエントリーした利用者を、エントリーが新しい順に返す
    @Select("""
            SELECT u.name, u.mail, e.created_at AS entered_at
            FROM entry_users e
            JOIN users u ON u.id = e.user_id
            WHERE e.tournament_id = #{tournamentId}
            ORDER BY e.created_at DESC, e.id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<ParticipantDto> selectParticipants(@Param("tournamentId") int tournamentId,
                                            @Param("limit") int limit,
                                            @Param("offset") int offset);

    @Select("SELECT COUNT(*) FROM entry_users WHERE tournament_id = #{tournamentId}")
    int countParticipants(int tournamentId);
}
