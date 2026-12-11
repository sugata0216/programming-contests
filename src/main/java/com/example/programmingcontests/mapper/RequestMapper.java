package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.Request;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RequestMapper {
    // 採番された id は request.id に入る
    @Insert("INSERT INTO requests (description) VALUES (#{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insertRequest(Request request);

    // 審査の状態は DB の既定値（not_reviewed）になる
    @Insert("INSERT INTO request_questions (request_id, question_id) VALUES (#{requestId}, #{questionId})")
    void insertRequestQuestion(@Param("requestId") int requestId, @Param("questionId") int questionId);
}
