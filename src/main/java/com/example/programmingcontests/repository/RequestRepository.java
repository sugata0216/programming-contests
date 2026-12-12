package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.Request;
import com.example.programmingcontests.mapper.RequestMapper;
import org.springframework.stereotype.Repository;

@Repository
public class RequestRepository {
    private final RequestMapper requestMapper;

    public RequestRepository(RequestMapper requestMapper) {
        this.requestMapper = requestMapper;
    }

    public void insertRequest(Request request) {
        requestMapper.insertRequest(request);
    }

    public void insertRequestQuestion(int requestId, int questionId) {
        requestMapper.insertRequestQuestion(requestId, questionId);
    }

    public Request getRequestByIdForUpdate(int id) {
        return requestMapper.getRequestByIdForUpdate(id);
    }

    public int updateRequestQuestionReview(int requestId, int questionId, String status, String reason) {
        return requestMapper.updateRequestQuestionReview(requestId, questionId, status, reason);
    }
}
