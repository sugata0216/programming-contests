package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Section;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SectionMapper {
    @Insert("INSERT INTO sections (question_id, name, content, display_order)"
            + " VALUES (#{questionId}, #{name}, #{content}, #{displayOrder})")
    void insertSection(Section section);
}
