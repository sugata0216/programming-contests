package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Section;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface SectionMapper {
    @Insert("INSERT INTO sections (question_id, name, content, display_order)"
            + " VALUES (#{questionId}, #{name}, #{content}, #{displayOrder})")
    void insertSection(Section section);

    @Select("SELECT * FROM sections WHERE question_id = #{questionId} ORDER BY display_order")
    List<Section> getSectionsByQuestionId(int questionId);

    @Delete("DELETE FROM sections WHERE question_id = #{questionId}")
    void deleteSectionsByQuestionId(int questionId);
}
