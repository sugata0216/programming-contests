package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.mapper.LanguageMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class LanguageRepository {
    private final LanguageMapper languageMapper;

    public LanguageRepository(LanguageMapper languageMapper) {
        this.languageMapper = languageMapper;
    }

    public Language getLanguageById(int id) {
        return languageMapper.getLanguageById(id);
    }

    public List<Language> getAllLanguages() {
        return languageMapper.getAllLanguages();
    }
}
