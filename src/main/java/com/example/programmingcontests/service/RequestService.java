package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionRequestHistoryDto;
import com.example.programmingcontests.dto.ReviewResultDto;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.Request;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class RequestService {
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");
    /** 履歴の日時の形式。例「2026/12/16(水) 10:30」 */
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy/MM/dd(E) HH:mm", Locale.JAPANESE);

    private final RequestRepository requestRepository;
    private final QuestionRepository questionRepository;
    private final RequestMailSender requestMailSender;
    private final UserRepository userRepository;

    public RequestService(RequestRepository requestRepository, QuestionRepository questionRepository,
                          RequestMailSender requestMailSender, UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.questionRepository = questionRepository;
        this.requestMailSender = requestMailSender;
        this.userRepository = userRepository;
    }

    // 選んだ問題を1件のチェックリクエストとして送り、管理者にメールで知らせる。送れない問題が1つでもあれば、全体を送らない。
    // メールを送れなければ例外をそのまま投げ、保存も取り消す(送り直せるようにするため)
    @Transactional
    public void createRequest(QuestionRequestForm form, LoginUserDetails loginUser) {
        if (loginUser.getRole().equals("ADMIN")) {
            throw new QuestionRequestNotAllowedException("管理者はリクエストを送れません");
        }
        List<Integer> questionIds = normalizeQuestionIds(form.getQuestionIds());
        if (questionIds.isEmpty()) {
            throw new InvalidQuestionRequestInputException("問題を選択してください");
        }
        if (form.getDescription() == null || form.getDescription().isBlank()) {
            throw new InvalidQuestionRequestInputException("説明を入力してください");
        }

        List<String> questionNames = new ArrayList<>();
        for (int questionId : questionIds) {
            questionNames.add(checkRequestable(questionId, loginUser).getName());
        }
        for (int questionId : questionIds) {
            if (questionRepository.markQuestionAsRequested(questionId, loginUser.getId()) == 0) {
                // 確認の後で状態が変わったとき。当てはまる例外を投げるために確認をやり直す
                checkRequestable(questionId, loginUser);
                throw new IllegalStateException("リクエストを送れませんでした: " + questionId);
            }
        }

        Request request = new Request();
        request.setDescription(form.getDescription());
        requestRepository.insertRequest(request);
        for (int questionId : questionIds) {
            requestRepository.insertRequestQuestion(request.getId(), questionId);
        }

        List<String> adminMails = userRepository.getAdminMails();
        if (!adminMails.isEmpty()) {
            requestMailSender.sendRequestNotice(adminMails, loginUser.getName(), form.getDescription(), questionNames);
        }
    }

    // リクエストに含まれる問題1問の判断（許可、または理由つきの拒否）を保存する。結果を送信するまでは上書きできる
    @Transactional
    public void reviewQuestion(int requestId, int questionId, QuestionReviewForm form, LoginUserDetails loginUser) {
        if (!loginUser.getRole().equals("ADMIN")) {
            throw new QuestionReviewNotAllowedException("問題の判断は管理者だけが行えます");
        }
        String decision = form.getDecision();
        if (!"approved".equals(decision) && !"not_approved".equals(decision)) {
            throw new InvalidQuestionReviewInputException("判断の値が正しくありません");
        }
        // 空白だけの理由は、入力なしとみなす
        boolean hasReason = form.getReason() != null && !form.getReason().isBlank();
        if (decision.equals("not_approved") && !hasReason) {
            throw new InvalidQuestionReviewInputException("拒否の理由を入力してください");
        }
        if (decision.equals("approved") && hasReason) {
            throw new InvalidQuestionReviewInputException("許可のときは理由を入力できません");
        }

        // 確認の後で結果が送信されないように、リクエストの行をロックしてから調べる
        Request request = requestRepository.getRequestByIdForUpdate(requestId);
        if (request == null) {
            throw new RequestQuestionNotFoundException("リクエストが見つかりません");
        }
        if (request.getReviewedAt() != null) {
            throw new QuestionReviewNotAllowedException("結果を送信済みのため、判断を変更できません");
        }
        String reason = hasReason ? form.getReason() : null;
        if (requestRepository.updateRequestQuestionReview(requestId, questionId, decision, reason) == 0) {
            // リクエストの行をロックしているので送信済みにはなっていない。問題がリクエストに含まれていない
            throw new RequestQuestionNotFoundException("この問題はリクエストに含まれていません");
        }
    }

    // 判断の結果を送信する。リクエストを送信済みにし、許可した問題を承認済みにして、問題の作成者にメールで知らせる。
    // メールは DB の更新の後に送り、失敗したら全体をロールバックする（未送信のまま残るので、送り直せる）
    @Transactional
    public void sendReviewResult(int requestId, LoginUserDetails loginUser) {
        if (!loginUser.getRole().equals("ADMIN")) {
            throw new QuestionReviewNotAllowedException("結果の送信は管理者だけが行えます");
        }
        // 確認の後で判断が変わったり、二重に送信されたりしないように、リクエストの行をロックしてから調べる
        Request request = requestRepository.getRequestByIdForUpdate(requestId);
        if (request == null) {
            throw new RequestQuestionNotFoundException("リクエストが見つかりません");
        }
        if (request.getReviewedAt() != null) {
            throw new QuestionReviewNotAllowedException("結果を送信済みです");
        }
        if (requestRepository.countUnreviewedRequestQuestions(requestId) > 0) {
            throw new UnreviewedQuestionRemainingException("まだ判断していない問題があります");
        }

        if (requestRepository.updateRequestReviewed(requestId, loginUser.getId()) == 0) {
            // リクエストの行をロックしているので、通常は起きない
            throw new QuestionReviewNotAllowedException("結果を送信済みです");
        }
        questionRepository.approveRequestedQuestions(requestId);

        // 作成者ごとに、その人の問題の結果だけを1通にまとめる（並びはリクエストに追加した順）
        Map<String, List<ReviewResultDto>> resultsByCreator = new LinkedHashMap<>();
        for (ReviewResultDto result : requestRepository.getReviewResults(requestId)) {
            resultsByCreator.computeIfAbsent(result.getCreatorMail(), mail -> new ArrayList<>()).add(result);
        }
        for (Map.Entry<String, List<ReviewResultDto>> entry : resultsByCreator.entrySet()) {
            requestMailSender.sendReviewResult(entry.getKey(), request.getDescription(), entry.getValue());
        }
    }

    // 問題詳細の画面に渡す、問題の名前とチェックリクエストの履歴を返す。
    // 見られる人は問題一覧と同じで、承認済みは大会運営と管理者の全員、それ以外は管理者と作成者だけ
    public QuestionDetailViewModel getQuestionDetail(int id, LoginUserDetails loginUser) {
        Question question = questionRepository.getQuestionById(id);
        if (question == null || question.isDeleted()) {
            throw new QuestionNotFoundException("問題が見つかりません");
        }
        boolean admin = loginUser.getRole().equals("ADMIN");
        if (!question.isApproved() && !admin && question.getCreatedUserId() != loginUser.getId()) {
            throw new QuestionViewNotAllowedException("この問題を見る権限がありません");
        }

        QuestionDetailViewModel viewModel = new QuestionDetailViewModel();
        viewModel.setId(question.getId());
        viewModel.setName(question.getName());
        viewModel.setRequestHistory(requestRepository.getRequestHistory(id).stream()
                .map(history -> toHistoryViewModel(history, admin))
                .toList());
        return viewModel;
    }

    // 管理者は結果を送信するまで判断を変えられるので、送信前の判断と理由は、管理者以外には渡さない
    private QuestionRequestHistoryViewModel toHistoryViewModel(QuestionRequestHistoryDto history, boolean admin) {
        boolean reviewVisible = admin || history.getReviewedAt() != null;
        QuestionRequestHistoryViewModel viewModel = new QuestionRequestHistoryViewModel();
        viewModel.setRequestedAtText(formatDateTime(history.getRequestedAt()));
        viewModel.setDescription(history.getDescription());
        viewModel.setStatusLabel(reviewVisible ? statusLabel(history.getQuestionStatus()) : "確認待ち");
        viewModel.setReviewReason(reviewVisible ? history.getReviewReason() : null);
        viewModel.setReviewerName(history.getReviewerName());
        viewModel.setReviewedAtText(history.getReviewedAt() == null ? null : formatDateTime(history.getReviewedAt()));
        return viewModel;
    }

    private String statusLabel(String questionStatus) {
        return switch (questionStatus) {
            case "approved" -> "承認";
            case "not_approved" -> "拒否";
            case "pending" -> "保留";
            default -> "確認待ち";
        };
    }

    private String formatDateTime(OffsetDateTime dateTime) {
        return dateTime.atZoneSameInstant(JST).format(DATE_TIME_FORMAT);
    }

    // 空と重複を除く。同時に送られてもデッドロックしないように、ロックする順番を id の昇順にそろえる
    private List<Integer> normalizeQuestionIds(List<Integer> questionIds) {
        if (questionIds == null) {
            return List.of();
        }
        return questionIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
    }

    // 問題の行をロックし、見つからない → 作成者でない → 承認済み → 承認待ち の順に調べる。送れるなら読んだ問題を返す
    private Question checkRequestable(int id, LoginUserDetails loginUser) {
        Question question = questionRepository.getQuestionByIdForUpdate(id);
        if (question == null || question.isDeleted()) {
            throw new QuestionNotFoundException("問題が見つかりません");
        }
        if (question.getCreatedUserId() != loginUser.getId()) {
            throw new QuestionRequestNotAllowedException("この問題のリクエストを送る権限がありません");
        }
        if (question.isApproved()) {
            throw new QuestionRequestNotAllowedException("「" + question.getName() + "」は承認済みのため、リクエストできません");
        }
        if (questionRepository.isQuestionAwaitingReview(id)) {
            throw new QuestionAwaitingReviewException("「" + question.getName() + "」は承認待ちのため、リクエストできません");
        }
        return question;
    }
}
