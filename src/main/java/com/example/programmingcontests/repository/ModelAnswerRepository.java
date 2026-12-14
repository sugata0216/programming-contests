package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.ModelAnswer;
import com.example.programmingcontests.mapper.ModelAnswerMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ModelAnswerRepository {
    private final ModelAnswerMapper modelAnswerMapper;

    public ModelAnswerRepository(ModelAnswerMapper modelAnswerMapper) {
        this.modelAnswerMapper = modelAnswerMapper;
    }

    public void insertModelAnswer(ModelAnswer modelAnswer) {
        modelAnswerMapper.insertModelAnswer(modelAnswer);
    }

    public List<ModelAnswer> getModelAnswersByQuestionId(int questionId) {
        return modelAnswerMapper.getModelAnswersByQuestionId(questionId);
    }

    public void deleteModelAnswersByQuestionId(int questionId) {
        modelAnswerMapper.deleteModelAnswersByQuestionId(questionId);
    }
}
