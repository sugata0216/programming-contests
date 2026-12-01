package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Language;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface LanguageMapper {
    @Select("SELECT * FROM languages WHERE id = #{id}")
    Language getLanguageById(int id);

    @Select("SELECT * FROM languages ORDER BY id")
    List<Language> getAllLanguages();
}
