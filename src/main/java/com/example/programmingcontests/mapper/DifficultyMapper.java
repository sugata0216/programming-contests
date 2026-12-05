package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Difficulty;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DifficultyMapper {
    @Select("SELECT * FROM difficulty ORDER BY id")
    List<Difficulty> getAllDifficulties();

    @Select("SELECT * FROM difficulty WHERE id = #{id}")
    Difficulty getDifficultyById(int id);
}
