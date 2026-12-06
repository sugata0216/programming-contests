package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Testcase;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TestcaseMapper {
    @Insert("INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)"
            + " VALUES (#{questionId}, #{stdin}, #{expectedOutput}, #{isSample}, #{displayOrder})")
    void insertTestcase(Testcase testcase);
}
