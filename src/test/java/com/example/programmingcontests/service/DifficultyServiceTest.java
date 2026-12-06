package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.repository.DifficultyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DifficultyServiceTest {
    private DifficultyRepository difficultyRepository;
    private DifficultyService difficultyService;

    @BeforeEach
    void setUp() {
        difficultyRepository = mock(DifficultyRepository.class);
        difficultyService = new DifficultyService(difficultyRepository);
    }

    @Test
    void getAllDifficulties_returnsRepositoryResult() {
        List<Difficulty> difficulties = List.of(new Difficulty());
        when(difficultyRepository.getAllDifficulties()).thenReturn(difficulties);
        assertSame(difficulties, difficultyService.getAllDifficulties());
    }
}
