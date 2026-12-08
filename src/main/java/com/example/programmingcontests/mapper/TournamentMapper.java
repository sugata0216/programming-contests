package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Tournament;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TournamentMapper {
    // 採番された id は tournament.id に入る。status、is_published、is_deleted、created_at は DB の既定値になる
    @Insert("INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, url)"
            + " VALUES (#{name}, #{date}, #{description}, #{timeLimit}, #{stopRemainingTime}, #{url})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insertTournament(Tournament tournament);

    // 論理削除済みの大会も数える
    @Select("SELECT EXISTS (SELECT 1 FROM tournaments WHERE url = #{url})")
    boolean existsTournamentByUrl(String url);
}
