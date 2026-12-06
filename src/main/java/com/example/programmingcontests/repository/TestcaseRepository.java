package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Testcase;
import com.example.programmingcontests.mapper.TestcaseMapper;
import org.springframework.stereotype.Repository;

@Repository
public class TestcaseRepository {
    private final TestcaseMapper testcaseMapper;

    public TestcaseRepository(TestcaseMapper testcaseMapper) {
        this.testcaseMapper = testcaseMapper;
    }

    public void insertTestcase(Testcase testcase) {
        testcaseMapper.insertTestcase(testcase);
    }
}
