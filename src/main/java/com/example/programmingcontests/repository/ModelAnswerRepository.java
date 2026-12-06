package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.ModelAnswer;
import com.example.programmingcontests.mapper.ModelAnswerMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ModelAnswerRepository {
    private final ModelAnswerMapper modelAnswerMapper;

    public ModelAnswerRepository(ModelAnswerMapper modelAnswerMapper) {
        this.modelAnswerMapper = modelAnswerMapper;
    }

    public void insertModelAnswer(ModelAnswer modelAnswer) {
        modelAnswerMapper.insertModelAnswer(modelAnswer);
    }
}
