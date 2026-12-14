package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Section;
import com.example.programmingcontests.mapper.SectionMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class SectionRepository {
    private final SectionMapper sectionMapper;

    public SectionRepository(SectionMapper sectionMapper) {
        this.sectionMapper = sectionMapper;
    }

    public void insertSection(Section section) {
        sectionMapper.insertSection(section);
    }

    public List<Section> getSectionsByQuestionId(int questionId) {
        return sectionMapper.getSectionsByQuestionId(questionId);
    }

    public void deleteSectionsByQuestionId(int questionId) {
        sectionMapper.deleteSectionsByQuestionId(questionId);
    }
}
