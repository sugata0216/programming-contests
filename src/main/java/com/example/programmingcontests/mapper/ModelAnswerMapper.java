package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.ModelAnswer;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface ModelAnswerMapper {
    @Insert("INSERT INTO model_answers (question_id, language_id, answer, created_user_id)"
            + " VALUES (#{questionId}, #{languageId}, #{answer}, #{createdUserId})")
    void insertModelAnswer(ModelAnswer modelAnswer);

    @Select("SELECT * FROM model_answers WHERE question_id = #{questionId} ORDER BY id")
    List<ModelAnswer> getModelAnswersByQuestionId(int questionId);

    @Delete("DELETE FROM model_answers WHERE question_id = #{questionId}")
    void deleteModelAnswersByQuestionId(int questionId);
}
