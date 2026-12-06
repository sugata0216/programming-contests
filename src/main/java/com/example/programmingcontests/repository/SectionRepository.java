package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Section;
import com.example.programmingcontests.mapper.SectionMapper;
import org.springframework.stereotype.Repository;

@Repository
public class SectionRepository {
    private final SectionMapper sectionMapper;

    public SectionRepository(SectionMapper sectionMapper) {
        this.sectionMapper = sectionMapper;
    }

    public void insertSection(Section section) {
        sectionMapper.insertSection(section);
    }
}
