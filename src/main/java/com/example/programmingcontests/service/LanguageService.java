package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.repository.LanguageRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LanguageService {
    private final LanguageRepository languageRepository;

    public LanguageService(LanguageRepository languageRepository) {
        this.languageRepository = languageRepository;
    }

    public List<Language> getAllLanguages() {
        return languageRepository.getAllLanguages();
    }
}
