package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Request;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RequestMapper {
    // 採番された id は request.id に入る
    @Insert("INSERT INTO requests (description) VALUES (#{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insertRequest(Request request);

    // 審査の状態は DB の既定値（not_reviewed）になる
    @Insert("INSERT INTO request_questions (request_id, question_id) VALUES (#{requestId}, #{questionId})")
    void insertRequestQuestion(@Param("requestId") int requestId, @Param("questionId") int questionId);

    // 判断を保存する間に結果が送信されないように、リクエストの行をロックして読む。なければ null
    @Select("SELECT * FROM requests WHERE id = #{id} FOR UPDATE")
    Request getRequestByIdForUpdate(int id);

    // 問題の判断を保存する。結果を送信済みのリクエストは更新しない。戻り値は更新件数
    @Update("UPDATE request_questions SET question_status = #{status}, review_reason = #{reason}"
            + " WHERE request_id = #{requestId} AND question_id = #{questionId}"
            + " AND EXISTS (SELECT 1 FROM requests WHERE id = #{requestId} AND reviewed_at IS NULL)")
    int updateRequestQuestionReview(@Param("requestId") int requestId, @Param("questionId") int questionId,
                                    @Param("status") String status, @Param("reason") String reason);
}
