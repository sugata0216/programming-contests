package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.Request;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidQuestionRequestInputException;
import com.example.programmingcontests.exception.InvalidQuestionReviewInputException;
import com.example.programmingcontests.exception.QuestionAwaitingReviewException;
import com.example.programmingcontests.exception.QuestionNotFoundException;
import com.example.programmingcontests.exception.QuestionRequestNotAllowedException;
import com.example.programmingcontests.exception.QuestionReviewNotAllowedException;
import com.example.programmingcontests.exception.RequestQuestionNotFoundException;
import com.example.programmingcontests.form.QuestionRequestForm;
import com.example.programmingcontests.form.QuestionReviewForm;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.RequestRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class RequestServiceTest {
    private RequestRepository requestRepository;
    private QuestionRepository questionRepository;
    private RequestService requestService;

    @BeforeEach
    void setUp() {
        requestRepository = mock(RequestRepository.class);
        questionRepository = mock(QuestionRepository.class);
        requestService = new RequestService(requestRepository, questionRepository);
        doAnswer(invocation -> {
            invocation.getArgument(0, Request.class).setId(10);
            return null;
        }).when(requestRepository).insertRequest(any());
        when(questionRepository.markQuestionAsRequested(anyInt(), anyInt())).thenReturn(1);
    }

    private LoginUserDetails organizer() {
        User user = new User();
        user.setId(2);
        user.setOrganizer(true);
        return new LoginUserDetails(user);
    }

    private LoginUserDetails admin() {
        User user = new User();
        user.setId(2);
        user.setAdmin(true);
        return new LoginUserDetails(user);
    }

    // organizer() が作った下書きの問題を用意する
    private Question draft(int id) {
        Question question = new Question();
        question.setId(id);
        question.setName("問題" + id);
        question.setDraft(true);
        question.setCreatedUserId(2);
        when(questionRepository.getQuestionByIdForUpdate(id)).thenReturn(question);
        return question;
    }

    private QuestionRequestForm form(Integer... questionIds) {
        QuestionRequestForm form = new QuestionRequestForm();
        form.setQuestionIds(new ArrayList<>(Arrays.asList(questionIds)));
        form.setDescription("確認お願いします");
        return form;
    }

    private <T extends Exception> void assertRejected(Class<T> type, String message,
                                                      QuestionRequestForm form, LoginUserDetails loginUser) {
        T e = assertThrows(type, () -> requestService.createRequest(form, loginUser));
        assertEquals(message, e.getMessage());
        verify(questionRepository, never()).markQuestionAsRequested(anyInt(), anyInt());
        verifyNoInteractions(requestRepository);
    }

    @Test
    void 複数の問題を1件のリクエストとして送る() {
        draft(3);
        draft(5);

        requestService.createRequest(form(5, 3), organizer());

        ArgumentCaptor<Request> request = ArgumentCaptor.forClass(Request.class);
        InOrder inOrder = inOrder(questionRepository, requestRepository);
        inOrder.verify(questionRepository).getQuestionByIdForUpdate(3);
        inOrder.verify(questionRepository).getQuestionByIdForUpdate(5);
        inOrder.verify(questionRepository).markQuestionAsRequested(3, 2);
        inOrder.verify(questionRepository).markQuestionAsRequested(5, 2);
        inOrder.verify(requestRepository).insertRequest(request.capture());
        inOrder.verify(requestRepository).insertRequestQuestion(10, 3);
        inOrder.verify(requestRepository).insertRequestQuestion(10, 5);
        verifyNoMoreInteractions(requestRepository);
        assertEquals("確認お願いします", request.getValue().getDescription());
    }

    @Test
    void 拒否された問題を再リクエストできる() {
        draft(3).setDraft(false);

        requestService.createRequest(form(3), organizer());

        verify(requestRepository).insertRequestQuestion(10, 3);
    }

    @Test
    void 同じ問題が重複していても1問として送る() {
        draft(3);

        requestService.createRequest(form(3, 3), organizer());

        verify(requestRepository, times(1)).insertRequestQuestion(10, 3);
    }

    @Test
    void 空のidは無視する() {
        draft(3);

        requestService.createRequest(form(null, 3), organizer());

        verify(requestRepository).insertRequest(any());
        verify(requestRepository).insertRequestQuestion(10, 3);
        verifyNoMoreInteractions(requestRepository);
    }

    @Test
    void 管理者は送れない() {
        draft(3);

        assertRejected(QuestionRequestNotAllowedException.class, "管理者はリクエストを送れません", form(3), admin());
    }

    @Test
    void 問題を選んでいなければ送れない() {
        QuestionRequestForm nullIds = form();
        nullIds.setQuestionIds(null);

        for (QuestionRequestForm form : List.of(form(), nullIds, form((Integer) null))) {
            assertRejected(InvalidQuestionRequestInputException.class, "問題を選択してください", form, organizer());
        }
    }

    @Test
    void 説明が空なら送れない() {
        draft(3);

        for (String description : new String[]{null, "", "　"}) {
            QuestionRequestForm form = form(3);
            form.setDescription(description);
            assertRejected(InvalidQuestionRequestInputException.class, "説明を入力してください", form, organizer());
        }
    }

    @Test
    void 問題がなければ送れない() {
        assertRejected(QuestionNotFoundException.class, "問題が見つかりません", form(3), organizer());
    }

    @Test
    void 削除済みの問題は送れない() {
        draft(3).setDeleted(true);

        assertRejected(QuestionNotFoundException.class, "問題が見つかりません", form(3), organizer());
    }

    @Test
    void 他人の問題は送れない() {
        draft(3).setCreatedUserId(9);

        assertRejected(QuestionRequestNotAllowedException.class,
                "この問題のリクエストを送る権限がありません", form(3), organizer());
    }

    @Test
    void 承認済みの問題は送れない() {
        draft(3).setApproved(true);

        assertRejected(QuestionRequestNotAllowedException.class,
                "「問題3」は承認済みのため、リクエストできません", form(3), organizer());
    }

    @Test
    void 承認待ちの問題は送れない() {
        draft(3).setDraft(false);
        when(questionRepository.isQuestionAwaitingReview(3)).thenReturn(true);

        assertRejected(QuestionAwaitingReviewException.class,
                "「問題3」は承認待ちのため、リクエストできません", form(3), organizer());
    }

    @Test
    void 問題が2つで2問目が送れなければ1問目も書き込まない() {
        draft(3);
        draft(5);
        when(questionRepository.isQuestionAwaitingReview(5)).thenReturn(true);

        assertRejected(QuestionAwaitingReviewException.class,
                "「問題5」は承認待ちのため、リクエストできません", form(3, 5), organizer());
    }

    @Test
    void 更新が0件なら確認をやり直して例外を投げる() {
        draft(3);
        when(questionRepository.markQuestionAsRequested(3, 2)).thenReturn(0);
        when(questionRepository.isQuestionAwaitingReview(3)).thenReturn(false, true);

        assertThrows(QuestionAwaitingReviewException.class,
                () -> requestService.createRequest(form(3), organizer()));
        verifyNoInteractions(requestRepository);
    }

    @Test
    void 更新が0件で確認も通るならIllegalStateException() {
        draft(3);
        when(questionRepository.markQuestionAsRequested(3, 2)).thenReturn(0);

        assertThrows(IllegalStateException.class, () -> requestService.createRequest(form(3), organizer()));
        verifyNoInteractions(requestRepository);
    }

    // ===== 問題ごとの判断（reviewQuestion） =====

    // 未送信のリクエスト 1 を用意し、問題 2 の更新が 1 件になるようにする
    private Request openRequest() {
        Request request = new Request();
        request.setId(1);
        when(requestRepository.getRequestByIdForUpdate(1)).thenReturn(request);
        when(requestRepository.updateRequestQuestionReview(eq(1), eq(2), any(), any())).thenReturn(1);
        return request;
    }

    private QuestionReviewForm reviewForm(String decision, String reason) {
        QuestionReviewForm form = new QuestionReviewForm();
        form.setDecision(decision);
        form.setReason(reason);
        return form;
    }

    private <T extends Exception> void assertReviewRejected(Class<T> type, String message,
                                                            QuestionReviewForm form, LoginUserDetails loginUser) {
        T e = assertThrows(type, () -> requestService.reviewQuestion(1, 2, form, loginUser));
        assertEquals(message, e.getMessage());
    }

    @Test
    void 許可を保存する() {
        openRequest();

        requestService.reviewQuestion(1, 2, reviewForm("approved", null), admin());

        verify(requestRepository).updateRequestQuestionReview(1, 2, "approved", null);
    }

    @Test
    void 許可で理由が空白だけなら理由なしで保存する() {
        openRequest();

        requestService.reviewQuestion(1, 2, reviewForm("approved", "  "), admin());

        verify(requestRepository).updateRequestQuestionReview(1, 2, "approved", null);
    }

    @Test
    void 拒否を理由つきで保存する() {
        openRequest();

        requestService.reviewQuestion(1, 2, reviewForm("not_approved", "直してください"), admin());

        verify(requestRepository).updateRequestQuestionReview(1, 2, "not_approved", "直してください");
    }

    @Test
    void 管理者でなければ判断できない() {
        assertReviewRejected(QuestionReviewNotAllowedException.class, "問題の判断は管理者だけが行えます",
                reviewForm("approved", null), organizer());

        verifyNoInteractions(requestRepository);
    }

    @Test
    void 判断の値が正しくなければエラー() {
        assertReviewRejected(InvalidQuestionReviewInputException.class, "判断の値が正しくありません",
                reviewForm("pending", null), admin());
        assertReviewRejected(InvalidQuestionReviewInputException.class, "判断の値が正しくありません",
                reviewForm(null, null), admin());

        verifyNoInteractions(requestRepository);
    }

    @Test
    void 拒否で理由がなければエラー() {
        assertReviewRejected(InvalidQuestionReviewInputException.class, "拒否の理由を入力してください",
                reviewForm("not_approved", null), admin());
        assertReviewRejected(InvalidQuestionReviewInputException.class, "拒否の理由を入力してください",
                reviewForm("not_approved", "  "), admin());

        verifyNoInteractions(requestRepository);
    }

    @Test
    void 許可で理由があればエラー() {
        assertReviewRejected(InvalidQuestionReviewInputException.class, "許可のときは理由を入力できません",
                reviewForm("approved", "ok"), admin());

        verifyNoInteractions(requestRepository);
    }

    @Test
    void リクエストがなければエラー() {
        when(requestRepository.getRequestByIdForUpdate(1)).thenReturn(null);

        assertReviewRejected(RequestQuestionNotFoundException.class, "リクエストが見つかりません",
                reviewForm("approved", null), admin());

        verify(requestRepository, never()).updateRequestQuestionReview(anyInt(), anyInt(), any(), any());
    }

    @Test
    void 送信済みなら判断できない() {
        openRequest().setReviewedAt(OffsetDateTime.now());

        assertReviewRejected(QuestionReviewNotAllowedException.class, "結果を送信済みのため、判断を変更できません",
                reviewForm("approved", null), admin());

        verify(requestRepository, never()).updateRequestQuestionReview(anyInt(), anyInt(), any(), any());
    }

    @Test
    void リクエストに含まれない問題ならエラー() {
        openRequest();
        when(requestRepository.updateRequestQuestionReview(eq(1), eq(2), any(), any())).thenReturn(0);

        assertReviewRejected(RequestQuestionNotFoundException.class, "この問題はリクエストに含まれていません",
                reviewForm("approved", null), admin());
    }
}
