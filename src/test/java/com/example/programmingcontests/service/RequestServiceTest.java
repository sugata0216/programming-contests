package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionRequestHistoryDto;
import com.example.programmingcontests.dto.ReviewResultDto;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.Request;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidQuestionRequestInputException;
import com.example.programmingcontests.exception.InvalidQuestionReviewInputException;
import com.example.programmingcontests.exception.QuestionAwaitingReviewException;
import com.example.programmingcontests.exception.QuestionNotFoundException;
import com.example.programmingcontests.exception.QuestionRequestNotAllowedException;
import com.example.programmingcontests.exception.QuestionReviewNotAllowedException;
import com.example.programmingcontests.exception.QuestionViewNotAllowedException;
import com.example.programmingcontests.exception.RequestQuestionNotFoundException;
import com.example.programmingcontests.exception.UnreviewedQuestionRemainingException;
import com.example.programmingcontests.form.QuestionRequestForm;
import com.example.programmingcontests.form.QuestionReviewForm;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.RequestRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.util.RequestMailSender;
import com.example.programmingcontests.viewmodel.QuestionDetailViewModel;
import com.example.programmingcontests.viewmodel.QuestionRequestHistoryViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.mail.MailSendException;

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
    private RequestMailSender requestMailSender;
    private UserRepository userRepository;
    private RequestService requestService;

    @BeforeEach
    void setUp() {
        requestRepository = mock(RequestRepository.class);
        questionRepository = mock(QuestionRepository.class);
        requestMailSender = mock(RequestMailSender.class);
        userRepository = mock(UserRepository.class);
        requestService = new RequestService(requestRepository, questionRepository, requestMailSender, userRepository);
        doAnswer(invocation -> {
            invocation.getArgument(0, Request.class).setId(10);
            return null;
        }).when(requestRepository).insertRequest(any());
        when(questionRepository.markQuestionAsRequested(anyInt(), anyInt())).thenReturn(1);
    }

    private LoginUserDetails organizer() {
        User user = new User();
        user.setId(2);
        user.setName("運営太郎");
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
        verify(requestMailSender, never()).sendRequestNotice(any(), any(), any(), any());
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
    void リクエストを送ると管理者に知らせる() {
        draft(5);
        draft(3);
        when(userRepository.getAdminMails()).thenReturn(List.of("admin1@example.com", "admin2@example.com"));

        requestService.createRequest(form(5, 3), organizer());

        // 問題はロックの順をそろえるため id の順に扱うので、問題名も id の順になる
        InOrder inOrder = inOrder(requestRepository, requestMailSender);
        inOrder.verify(requestRepository).insertRequestQuestion(10, 5);
        inOrder.verify(requestMailSender).sendRequestNotice(List.of("admin1@example.com", "admin2@example.com"),
                "運営太郎", "確認お願いします", List.of("問題3", "問題5"));
    }

    @Test
    void 重複した問題は1回だけ知らせる() {
        draft(5);
        when(userRepository.getAdminMails()).thenReturn(List.of("admin1@example.com"));

        requestService.createRequest(form(5, 5), organizer());

        verify(requestMailSender).sendRequestNotice(List.of("admin1@example.com"), "運営太郎", "確認お願いします",
                List.of("問題5"));
    }

    @Test
    void 管理者がいなければ知らせずに保存する() {
        draft(5);
        when(userRepository.getAdminMails()).thenReturn(List.of());

        requestService.createRequest(form(5), organizer());

        verify(requestRepository).insertRequestQuestion(10, 5);
        verify(requestMailSender, never()).sendRequestNotice(any(), any(), any(), any());
    }

    @Test
    void 知らせを送れなければ例外を投げる() {
        draft(5);
        when(userRepository.getAdminMails()).thenReturn(List.of("admin1@example.com"));
        MailSendException error = new MailSendException("送れません");
        doThrow(error).when(requestMailSender).sendRequestNotice(any(), any(), any(), any());

        MailSendException e = assertThrows(MailSendException.class,
                () -> requestService.createRequest(form(5), organizer()));
        assertSame(error, e);
    }

    @Test
    void 入力エラーなら知らせない() {
        when(userRepository.getAdminMails()).thenReturn(List.of("admin1@example.com"));
        QuestionRequestForm form = form(5);
        form.setDescription(" ");

        assertThrows(InvalidQuestionRequestInputException.class, () -> requestService.createRequest(form, organizer()));
        verify(requestMailSender, never()).sendRequestNotice(any(), any(), any(), any());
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

    // 結果を送信できる状態のリクエスト（説明「確認お願いします」、未判断0件、送信済みへの更新は1件）
    private Request sendableRequest(List<ReviewResultDto> results) {
        Request request = new Request();
        request.setId(1);
        request.setDescription("確認お願いします");
        when(requestRepository.getRequestByIdForUpdate(1)).thenReturn(request);
        when(requestRepository.countUnreviewedRequestQuestions(1)).thenReturn(0);
        when(requestRepository.updateRequestReviewed(1, 2)).thenReturn(1);
        when(requestRepository.getReviewResults(1)).thenReturn(results);
        return request;
    }

    private ReviewResultDto result(String name, String status, String mail) {
        ReviewResultDto dto = new ReviewResultDto();
        dto.setQuestionName(name);
        dto.setQuestionStatus(status);
        dto.setReviewReason(status.equals("not_approved") ? "直してください" : null);
        dto.setCreatorMail(mail);
        return dto;
    }

    private <T extends Exception> void assertSendRejected(Class<T> type, String message, LoginUserDetails loginUser) {
        T e = assertThrows(type, () -> requestService.sendReviewResult(1, loginUser));
        assertEquals(message, e.getMessage());
        verify(requestRepository, never()).updateRequestReviewed(anyInt(), anyInt());
        verify(questionRepository, never()).approveRequestedQuestions(anyInt());
        verify(requestMailSender, never()).sendReviewResult(any(), any(), any());
    }

    @Test
    void 結果を送信する() {
        List<ReviewResultDto> results = List.of(
                result("問題A", "approved", "owner@example.com"),
                result("問題B", "not_approved", "owner@example.com"));
        sendableRequest(results);

        requestService.sendReviewResult(1, admin());

        InOrder inOrder = inOrder(requestRepository, questionRepository, requestMailSender);
        inOrder.verify(requestRepository).updateRequestReviewed(1, 2);
        inOrder.verify(questionRepository).approveRequestedQuestions(1);
        inOrder.verify(requestMailSender).sendReviewResult("owner@example.com", "確認お願いします", results);
    }

    @Test
    void 作成者ごとにメールを分ける() {
        ReviewResultDto a1 = result("問題A1", "approved", "a@example.com");
        ReviewResultDto b1 = result("問題B1", "not_approved", "b@example.com");
        ReviewResultDto a2 = result("問題A2", "not_approved", "a@example.com");
        sendableRequest(List.of(a1, b1, a2));

        requestService.sendReviewResult(1, admin());

        verify(requestMailSender).sendReviewResult("a@example.com", "確認お願いします", List.of(a1, a2));
        verify(requestMailSender).sendReviewResult("b@example.com", "確認お願いします", List.of(b1));
        verify(requestMailSender, times(2)).sendReviewResult(any(), any(), any());
    }

    @Test
    void 管理者でなければ送信できない() {
        assertSendRejected(QuestionReviewNotAllowedException.class, "結果の送信は管理者だけが行えます", organizer());

        verify(requestRepository, never()).getRequestByIdForUpdate(anyInt());
    }

    @Test
    void リクエストがなければ送信できない() {
        when(requestRepository.getRequestByIdForUpdate(1)).thenReturn(null);

        assertSendRejected(RequestQuestionNotFoundException.class, "リクエストが見つかりません", admin());
    }

    @Test
    void 送信済みなら送信できない() {
        sendableRequest(List.of()).setReviewedAt(OffsetDateTime.now());

        assertSendRejected(QuestionReviewNotAllowedException.class, "結果を送信済みです", admin());
    }

    @Test
    void 未判断の問題があれば送信できない() {
        sendableRequest(List.of());
        when(requestRepository.countUnreviewedRequestQuestions(1)).thenReturn(1);

        assertSendRejected(UnreviewedQuestionRemainingException.class, "まだ判断していない問題があります", admin());
    }

    @Test
    void 送信済みへの更新が0件ならエラー() {
        sendableRequest(List.of());
        when(requestRepository.updateRequestReviewed(1, 2)).thenReturn(0);

        QuestionReviewNotAllowedException e = assertThrows(QuestionReviewNotAllowedException.class,
                () -> requestService.sendReviewResult(1, admin()));

        assertEquals("結果を送信済みです", e.getMessage());
        verify(questionRepository, never()).approveRequestedQuestions(anyInt());
        verify(requestMailSender, never()).sendReviewResult(any(), any(), any());
    }

    @Test
    void メールの送信に失敗したら例外を伝える() {
        sendableRequest(List.of(result("問題A", "approved", "owner@example.com")));
        MailSendException failure = new MailSendException("送信できません");
        doThrow(failure).when(requestMailSender).sendReviewResult(any(), any(), any());

        MailSendException e = assertThrows(MailSendException.class, () -> requestService.sendReviewResult(1, admin()));

        assertSame(failure, e);
    }

    // 問題詳細を開く問題を用意する。organizer() と admin() の id は 2
    private Question questionForDetail(int createdUserId, boolean approved) {
        Question question = new Question();
        question.setId(3);
        question.setName("問題3");
        question.setCreatedUserId(createdUserId);
        question.setApproved(approved);
        when(questionRepository.getQuestionById(3)).thenReturn(question);
        return question;
    }

    private QuestionRequestHistoryDto history(String status, String reason, boolean sent) {
        QuestionRequestHistoryDto history = new QuestionRequestHistoryDto();
        // 日本時間では 2026/12/16 10:30
        history.setRequestedAt(OffsetDateTime.parse("2026-12-16T01:30:00Z"));
        history.setDescription("確認お願いします");
        history.setQuestionStatus(status);
        history.setReviewReason(reason);
        if (sent) {
            history.setReviewerName("管理花子");
            history.setReviewedAt(OffsetDateTime.parse("2026-12-16T15:05:00Z"));
        }
        return history;
    }

    @Test
    void 問題詳細に名前と送信済みの履歴を渡す() {
        questionForDetail(2, false);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(history("not_approved", "直してください", true)));

        QuestionDetailViewModel detail = requestService.getQuestionDetail(3, organizer());

        assertEquals(3, detail.getId());
        assertEquals("問題3", detail.getName());
        assertEquals(1, detail.getRequestHistory().size());
        QuestionRequestHistoryViewModel history = detail.getRequestHistory().get(0);
        assertEquals("2026/12/16(水) 10:30", history.getRequestedAtText());
        assertEquals("確認お願いします", history.getDescription());
        assertEquals("拒否", history.getStatusLabel());
        assertEquals("直してください", history.getReviewReason());
        assertEquals("管理花子", history.getReviewerName());
        assertEquals("2026/12/17(木) 00:05", history.getReviewedAtText());
    }

    @Test
    void 送信前の判断と理由は大会運営に渡さない() {
        questionForDetail(2, false);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(history("not_approved", "直してください", false)));

        QuestionRequestHistoryViewModel history =
                requestService.getQuestionDetail(3, organizer()).getRequestHistory().get(0);

        assertEquals("確認待ち", history.getStatusLabel());
        assertNull(history.getReviewReason());
        assertNull(history.getReviewerName());
        assertNull(history.getReviewedAtText());
    }

    @Test
    void 送信前の判断と理由を管理者に渡す() {
        questionForDetail(9, false);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(history("not_approved", "直してください", false)));

        QuestionRequestHistoryViewModel history =
                requestService.getQuestionDetail(3, admin()).getRequestHistory().get(0);

        assertEquals("拒否", history.getStatusLabel());
        assertEquals("直してください", history.getReviewReason());
        assertNull(history.getReviewedAtText());
    }

    @Test
    void 履歴の状態を画面の言葉にする() {
        questionForDetail(9, false);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(
                history("not_reviewed", null, false), history("pending", null, false),
                history("approved", null, true), history("not_approved", "直してください", true)));

        List<String> labels = requestService.getQuestionDetail(3, admin()).getRequestHistory().stream()
                .map(QuestionRequestHistoryViewModel::getStatusLabel).toList();

        assertEquals(List.of("確認待ち", "保留", "承認", "拒否"), labels);
    }

    @Test
    void 承認済みの問題はほかの大会運営も見られてリクエストがなければ履歴は空() {
        questionForDetail(9, true);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of());

        assertTrue(requestService.getQuestionDetail(3, organizer()).getRequestHistory().isEmpty());
    }

    @Test
    void 承認済みでないほかの人の問題は大会運営には見せない() {
        questionForDetail(9, false);

        QuestionViewNotAllowedException e = assertThrows(QuestionViewNotAllowedException.class,
                () -> requestService.getQuestionDetail(3, organizer()));

        assertEquals("この問題を見る権限がありません", e.getMessage());
        verifyNoInteractions(requestRepository);
    }

    @Test
    void ないか削除済みの問題の詳細は見つからない() {
        assertThrows(QuestionNotFoundException.class, () -> requestService.getQuestionDetail(99, admin()));

        questionForDetail(2, true).setDeleted(true);
        assertThrows(QuestionNotFoundException.class, () -> requestService.getQuestionDetail(3, admin()));
        verifyNoInteractions(requestRepository);
    }
}
