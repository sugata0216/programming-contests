package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Testcase;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface TestcaseMapper {
    @Insert("INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)"
            + " VALUES (#{questionId}, #{stdin}, #{expectedOutput}, #{isSample}, #{displayOrder})")
    void insertTestcase(Testcase testcase);

    @Select("SELECT * FROM testcases WHERE question_id = #{questionId} ORDER BY display_order")
    List<Testcase> getTestcasesByQuestionId(int questionId);

    @Delete("DELETE FROM testcases WHERE question_id = #{questionId}")
    void deleteTestcasesByQuestionId(int questionId);
}
