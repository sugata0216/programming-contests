package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.GradingResultDto;
import com.example.programmingcontests.dto.PendingSubmissionResultDto;
import com.example.programmingcontests.dto.UngradedTestcaseDto;
import com.example.programmingcontests.entity.SubmissionResult;
import com.example.programmingcontests.mapper.SubmissionResultMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SubmissionResultRepository {
    private final SubmissionResultMapper submissionResultMapper;

    public SubmissionResultRepository(SubmissionResultMapper submissionResultMapper) {
        this.submissionResultMapper = submissionResultMapper;
    }

    public List<UngradedTestcaseDto> selectUngradedTestcases(int limit) {
        return submissionResultMapper.selectUngradedTestcases(limit);
    }

    public void insertSubmissionResults(List<SubmissionResult> results) {
        submissionResultMapper.insertSubmissionResults(results);
    }

    public int countPendingResults() {
        return submissionResultMapper.countPendingResults();
    }

    public List<PendingSubmissionResultDto> selectPendingResults(int retryMinutes, int limit) {
        return submissionResultMapper.selectPendingResults(retryMinutes, limit);
    }

    public void updateJudgedResult(SubmissionResult result) {
        submissionResultMapper.updateJudgedResult(result);
    }

    public void deletePendingResult(int id) {
        submissionResultMapper.deletePendingResult(id);
    }

    /** 全テストケースの判定が済み、得点がまだない解答に得点を入れる */
    public void updateScores() {
        submissionResultMapper.updateScores();
    }

    /** 自分が提出した解答の採点結果の集計。提出していなければ null */
    public GradingResultDto selectGradingResult(String url, int questionId, int userId) {
        return submissionResultMapper.selectGradingResult(url, questionId, userId);
    }
}
