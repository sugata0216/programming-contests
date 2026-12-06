package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.ModelAnswer;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ModelAnswerMapper {
    @Insert("INSERT INTO model_answers (question_id, language_id, answer, created_user_id)"
            + " VALUES (#{questionId}, #{languageId}, #{answer}, #{createdUserId})")
    void insertModelAnswer(ModelAnswer modelAnswer);
}
