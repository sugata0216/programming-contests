package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import org.apache.ibatis.annotations.*;

@Mapper
public interface TournamentNoticeTokenMapper {
    @Insert("INSERT INTO tournament_notice_tokens (user_id, tournament_id, token_hash)"
            + " VALUES (#{userId}, #{tournamentId}, #{tokenHash})")
    void insertToken(TournamentNoticeToken token);

    // トークンが指す利用者と大会。使えるのは、公開済みの大会が始まるまで。使えなければ null
    @Select("SELECT n.user_id, t.url AS tournament_url"
            + " FROM tournament_notice_tokens n"
            + " JOIN tournaments t ON t.id = n.tournament_id"
            + " WHERE n.token_hash = #{tokenHash}"
            + " AND t.is_published = true AND t.is_deleted = false"
            + " AND t.status = 'before' AND t.date > current_timestamp")
    VerificationTargetDto getVerificationTarget(String tokenHash);

    // 利用者と大会の組のトークンを消す（再送のとき、新しいものに入れ替えるため）
    @Delete("DELETE FROM tournament_notice_tokens WHERE user_id = #{userId} AND tournament_id = #{tournamentId}")
    int deleteToken(@Param("userId") int userId, @Param("tournamentId") int tournamentId);

    // 直近1分以内に、同じ利用者・大会のトークンを作っているか（連続送信を防ぐ）
    @Select("SELECT EXISTS (SELECT 1 FROM tournament_notice_tokens"
            + " WHERE user_id = #{userId} AND tournament_id = #{tournamentId}"
            + " AND created_at > current_timestamp - interval '1 minute')")
    boolean existsRecentToken(@Param("userId") int userId, @Param("tournamentId") int tournamentId);
}
