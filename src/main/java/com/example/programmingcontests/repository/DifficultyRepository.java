package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.mapper.DifficultyMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DifficultyRepository {
    private final DifficultyMapper difficultyMapper;

    public DifficultyRepository(DifficultyMapper difficultyMapper) {
        this.difficultyMapper = difficultyMapper;
    }

    public List<Difficulty> getAllDifficulties() {
        return difficultyMapper.getAllDifficulties();
    }

    public Difficulty getDifficultyById(int id) {
        return difficultyMapper.getDifficultyById(id);
    }
}
