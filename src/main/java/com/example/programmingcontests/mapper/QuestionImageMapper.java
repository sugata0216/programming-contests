package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.QuestionImage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

// name は uuid 型のカラム。MyBatis に UUID の型ハンドラーがないため、Java 側では String で扱い SQL で変換する
@Mapper
public interface QuestionImageMapper {
    @Insert("INSERT INTO question_images (question_id, name, title, mimetype, created_user_id)"
            + " VALUES (#{questionId}, CAST(#{name} AS uuid), #{title}, #{mimetype}, #{createdUserId})")
    void insertQuestionImage(QuestionImage image);

    @Select("SELECT EXISTS (SELECT 1 FROM question_images WHERE name = CAST(#{name} AS uuid))")
    boolean existsQuestionImageByName(String name);

    @Select("SELECT id, question_id, CAST(name AS varchar) AS name, title, mimetype, created_at, created_user_id"
            + " FROM question_images WHERE name = CAST(#{name} AS uuid)")
    QuestionImage getQuestionImageByName(String name);

    // 問題の画像を、登録した順に返す
    @Select("SELECT id, question_id, CAST(name AS varchar) AS name, title, mimetype, created_at, created_user_id"
            + " FROM question_images WHERE question_id = #{questionId} ORDER BY id")
    List<QuestionImage> getQuestionImagesByQuestionId(int questionId);

    @Select("SELECT count(*) FROM question_images WHERE question_id = #{questionId}")
    int countQuestionImagesByQuestionId(int questionId);
}
