package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.QuestionRequestHistoryDto;
import com.example.programmingcontests.dto.ReviewResultDto;
import com.example.programmingcontests.entity.Request;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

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

    // まだ判断していない（許可でも拒否でもない）問題の数
    @Select("SELECT count(*) FROM request_questions"
            + " WHERE request_id = #{requestId} AND question_status NOT IN ('approved', 'not_approved')")
    int countUnreviewedRequestQuestions(int requestId);

    // 結果を送信済みにする。送信済みのリクエストは更新しない。戻り値は更新件数
    @Update("UPDATE requests SET reviewed_at = current_timestamp, reviewed_user_id = #{reviewedUserId}"
            + " WHERE id = #{requestId} AND reviewed_at IS NULL")
    int updateRequestReviewed(@Param("requestId") int requestId, @Param("reviewedUserId") int reviewedUserId);

    // 結果のメールに書く、問題ごとの判断と作成者のメールアドレス。リクエストに追加した順
    @Select("SELECT q.name AS question_name, rq.question_status, rq.review_reason, u.mail AS creator_mail"
            + " FROM request_questions rq"
            + " JOIN questions q ON q.id = rq.question_id"
            + " JOIN users u ON u.id = q.created_user_id"
            + " WHERE rq.request_id = #{requestId}"
            + " ORDER BY rq.id")
    List<ReviewResultDto> getReviewResults(int requestId);

    // 問題1問の、チェックリクエストの履歴。新しいリクエストから順に並べる
    @Select("SELECT r.id AS request_id, r.created_at AS requested_at, r.description, rq.question_status, rq.review_reason,"
            + " u.name AS reviewer_name, r.reviewed_at"
            + " FROM request_questions rq"
            + " JOIN requests r ON r.id = rq.request_id"
            + " LEFT JOIN users u ON u.id = r.reviewed_user_id"
            + " WHERE rq.question_id = #{questionId}"
            + " ORDER BY r.created_at DESC, r.id DESC")
    List<QuestionRequestHistoryDto> getRequestHistory(int questionId);
}
