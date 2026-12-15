package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.QuestionImage;
import com.example.programmingcontests.mapper.QuestionImageMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class QuestionImageRepository {
    private final QuestionImageMapper questionImageMapper;

    public QuestionImageRepository(QuestionImageMapper questionImageMapper) {
        this.questionImageMapper = questionImageMapper;
    }

    public void insertQuestionImage(QuestionImage image) {
        questionImageMapper.insertQuestionImage(image);
    }

    public boolean existsQuestionImageByName(String name) {
        return questionImageMapper.existsQuestionImageByName(name);
    }

    public QuestionImage getQuestionImageByName(String name) {
        return questionImageMapper.getQuestionImageByName(name);
    }

    public List<QuestionImage> getQuestionImagesByQuestionId(int questionId) {
        return questionImageMapper.getQuestionImagesByQuestionId(questionId);
    }

    public int countQuestionImagesByQuestionId(int questionId) {
        return questionImageMapper.countQuestionImagesByQuestionId(questionId);
    }
}
