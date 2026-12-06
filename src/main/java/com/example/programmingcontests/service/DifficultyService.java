package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.repository.DifficultyRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DifficultyService {
    private final DifficultyRepository difficultyRepository;

    public DifficultyService(DifficultyRepository difficultyRepository) {
        this.difficultyRepository = difficultyRepository;
    }

    public List<Difficulty> getAllDifficulties() {
        return difficultyRepository.getAllDifficulties();
    }
}
