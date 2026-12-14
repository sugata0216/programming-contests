package com.example.programmingcontests.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TournamentEntryMapper {
    @Select("SELECT EXISTS (SELECT 1 FROM entry_users eu "
            + "JOIN tournaments t ON t.id = eu.tournament_id "
            + "WHERE t.url = #{url} AND eu.user_id = #{userId})")
    boolean isEntered(@Param("url") String url, @Param("userId") int userId);

    // 受付中の大会だけ登録する。T-30後の申込はその場で確定扱い（時刻から導出）。
    @Insert("INSERT INTO entry_users (user_id, tournament_id) "
            + "SELECT #{userId}, t.id FROM tournaments t "
            + "WHERE t.url = #{url} AND t.is_published = true AND t.is_deleted = false "
            + "AND t.status = 'before' AND t.date > CURRENT_TIMESTAMP "
            + "ON CONFLICT (user_id, tournament_id) DO NOTHING")
    int insertIfOpen(@Param("url") String url, @Param("userId") int userId);

    // 開始30分前を過ぎたら削除できない。辞退時はレコード自体を削除する。
    @Delete("DELETE FROM entry_users eu USING tournaments t "
            + "WHERE eu.tournament_id = t.id AND t.url = #{url} "
            + "AND eu.user_id = #{userId} AND t.status = 'before' "
            + "AND t.date > CURRENT_TIMESTAMP + INTERVAL '30 minutes'")
    int deleteBeforeConfirmation(@Param("url") String url, @Param("userId") int userId);
}
