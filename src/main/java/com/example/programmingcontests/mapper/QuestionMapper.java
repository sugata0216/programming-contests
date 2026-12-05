package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Question;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

// 問題一覧の3つのタブ。どの問題も、どれか1つのタブにだけ入る
//   承認済み: is_approved = true
//   仮保存: is_draft = true かつ is_approved = false
//   リクエスト済み: is_draft = false かつ is_approved = false（確認待ち・拒否・保留）
// 一覧では問題文と説明を使わないので、取得しない
@Mapper
public interface QuestionMapper {
    @Select("SELECT id, name, difficulty, notes, is_draft, is_approved, created_at, created_user_id, updated_at, updated_user_id, is_deleted"
            + " FROM questions WHERE is_approved = true AND is_deleted = false ORDER BY id")
    List<Question> getApprovedQuestions();

    @Select("SELECT id, name, difficulty, notes, is_draft, is_approved, created_at, created_user_id, updated_at, updated_user_id, is_deleted"
            + " FROM questions WHERE is_draft = true AND is_approved = false AND is_deleted = false ORDER BY id")
    List<Question> getDraftQuestions();

    @Select("SELECT id, name, difficulty, notes, is_draft, is_approved, created_at, created_user_id, updated_at, updated_user_id, is_deleted"
            + " FROM questions WHERE is_draft = true AND is_approved = false AND is_deleted = false AND created_user_id = #{createdUserId} ORDER BY id")
    List<Question> getDraftQuestionsByCreatedUserId(int createdUserId);

    @Select("SELECT id, name, difficulty, notes, is_draft, is_approved, created_at, created_user_id, updated_at, updated_user_id, is_deleted"
            + " FROM questions WHERE is_draft = false AND is_approved = false AND is_deleted = false ORDER BY id")
    List<Question> getRequestedQuestions();

    @Select("SELECT id, name, difficulty, notes, is_draft, is_approved, created_at, created_user_id, updated_at, updated_user_id, is_deleted"
            + " FROM questions WHERE is_draft = false AND is_approved = false AND is_deleted = false AND created_user_id = #{createdUserId} ORDER BY id")
    List<Question> getRequestedQuestionsByCreatedUserId(int createdUserId);

    // 採番された id は question.id に入る
    @Insert("INSERT INTO questions (name, difficulty, notes, statement, explanation_input, explanation_output, created_user_id)"
            + " VALUES (#{name}, #{difficulty}, #{notes}, #{statement}, #{explanationInput}, #{explanationOutput}, #{createdUserId})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insertQuestion(Question question);

    // 論理削除済みの問題も数える
    @Select("SELECT EXISTS (SELECT 1 FROM questions WHERE name = #{name})")
    boolean existsQuestionByName(String name);
}
