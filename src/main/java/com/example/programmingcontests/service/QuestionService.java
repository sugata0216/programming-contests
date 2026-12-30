package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionListItemDto;
import com.example.programmingcontests.dto.QuestionRequestHistoryDto;
import com.example.programmingcontests.dto.QuestionTournamentDto;
import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.ModelAnswer;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.QuestionImage;
import com.example.programmingcontests.entity.Section;
import com.example.programmingcontests.entity.Testcase;
import com.example.programmingcontests.exception.InvalidQuestionEditInputException;
import com.example.programmingcontests.exception.InvalidQuestionInputException;
import com.example.programmingcontests.exception.QuestionAwaitingReviewException;
import com.example.programmingcontests.exception.QuestionDeleteNotAllowedException;
import com.example.programmingcontests.exception.QuestionEditNotAllowedException;
import com.example.programmingcontests.exception.QuestionImageNotFoundException;
import com.example.programmingcontests.exception.QuestionInUpcomingTournamentException;
import com.example.programmingcontests.exception.QuestionNotFoundException;
import com.example.programmingcontests.exception.QuestionViewNotAllowedException;
import com.example.programmingcontests.form.ModelAnswerForm;
import com.example.programmingcontests.form.QuestionForm;
import com.example.programmingcontests.form.SectionForm;
import com.example.programmingcontests.form.TestcaseForm;
import com.example.programmingcontests.repository.DifficultyRepository;
import com.example.programmingcontests.repository.LanguageRepository;
import com.example.programmingcontests.repository.ModelAnswerRepository;
import com.example.programmingcontests.repository.QuestionImageRepository;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.RequestRepository;
import com.example.programmingcontests.repository.SectionRepository;
import com.example.programmingcontests.repository.TestcaseRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.util.ImageFileStorage;
import com.example.programmingcontests.util.ImageType;
import com.example.programmingcontests.viewmodel.ModelAnswerViewModel;
import com.example.programmingcontests.viewmodel.QuestionDetailViewModel;
import com.example.programmingcontests.viewmodel.QuestionImageViewModel;
import com.example.programmingcontests.viewmodel.QuestionListItemViewModel;
import com.example.programmingcontests.viewmodel.QuestionRequestHistoryViewModel;
import com.example.programmingcontests.viewmodel.QuestionTournamentViewModel;
import com.example.programmingcontests.viewmodel.RequestedQuestionGroupViewModel;
import com.example.programmingcontests.viewmodel.SectionViewModel;
import com.example.programmingcontests.viewmodel.TestcaseViewModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class QuestionService {
    private static final int NAME_MAX_LENGTH = 255;
    private static final int TEXT_MAX_LENGTH = 49_999;
    private static final int IMAGE_MAX_COUNT = 10;
    private static final int IMAGE_MAX_BYTES = 5 * 1024 * 1024;

    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");
    /** 履歴の日時の形式。例「2026/12/16(水) 10:30」 */
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy/MM/dd(E) HH:mm", Locale.JAPANESE);

    private final QuestionRepository questionRepository;
    private final SectionRepository sectionRepository;
    private final TestcaseRepository testcaseRepository;
    private final ModelAnswerRepository modelAnswerRepository;
    private final QuestionImageRepository questionImageRepository;
    private final DifficultyRepository difficultyRepository;
    private final LanguageRepository languageRepository;
    private final RequestRepository requestRepository;
    private final ImageFileStorage imageFileStorage;

    public QuestionService(QuestionRepository questionRepository,
                           SectionRepository sectionRepository,
                           TestcaseRepository testcaseRepository,
                           ModelAnswerRepository modelAnswerRepository,
                           QuestionImageRepository questionImageRepository,
                           DifficultyRepository difficultyRepository,
                           LanguageRepository languageRepository,
                           RequestRepository requestRepository,
                           ImageFileStorage imageFileStorage) {
        this.questionRepository = questionRepository;
        this.sectionRepository = sectionRepository;
        this.testcaseRepository = testcaseRepository;
        this.modelAnswerRepository = modelAnswerRepository;
        this.questionImageRepository = questionImageRepository;
        this.difficultyRepository = difficultyRepository;
        this.languageRepository = languageRepository;
        this.requestRepository = requestRepository;
        this.imageFileStorage = imageFileStorage;
    }

    // 承認済みの問題は、大会運営も管理者もすべて見られる。keyword（問題名の一部）と difficulty は、なければ絞り込まない
    public List<QuestionListItemViewModel> getApprovedQuestions(String keyword, Integer difficulty,
                                                                LoginUserDetails loginUser) {
        // 問題の数だけ問い合わせないように、使う大会はまとめて取り、問題ごとに分ける
        Map<Integer, List<QuestionTournamentViewModel>> tournaments = questionRepository.getQuestionTournaments().stream()
                .collect(Collectors.groupingBy(QuestionTournamentDto::getQuestionId,
                        Collectors.mapping(this::toTournamentViewModel, Collectors.toList())));
        return questionRepository.getApprovedListItems(keyword == null ? "" : keyword.strip(), difficulty).stream()
                .map(item -> {
                    QuestionListItemViewModel viewModel = toOperableItemViewModel(item, true, loginUser);
                    viewModel.setTournaments(tournaments.getOrDefault(item.getId(), List.of()));
                    return viewModel;
                }).toList();
    }

    // 状態の決め方は大会一覧（TournamentService）と同じ
    private QuestionTournamentViewModel toTournamentViewModel(QuestionTournamentDto tournament) {
        QuestionTournamentViewModel viewModel = new QuestionTournamentViewModel();
        viewModel.setId(tournament.getTournamentId());
        viewModel.setName(tournament.getTournamentName());
        viewModel.setStatusLabel(switch (tournament.getStatus()) {
            case "ongoing" -> "開催中";
            case "after" -> "終了";
            default -> tournament.isPublished() ? "公開済み" : "下書き";
        });
        return viewModel;
    }

    // 仮保存の問題は、管理者はすべて、それ以外（大会運営）は自分が作った問題だけ見られる
    public List<QuestionListItemViewModel> getDraftQuestions(LoginUserDetails loginUser) {
        return questionRepository.getDraftListItems(isAdmin(loginUser) ? null : loginUser.getId()).stream()
                .map(item -> toOperableItemViewModel(item, false, loginUser)).toList();
    }

    // リクエスト済みの問題は、管理者はすべて、それ以外（大会運営）は自分が作った問題だけ見られる。
    // 結果が未送信のものはリクエストごとに、送信済みのものと、リクエストの記録がないものは、それぞれ1つにまとめる
    public List<RequestedQuestionGroupViewModel> getRequestedQuestionGroups(LoginUserDetails loginUser) {
        boolean admin = isAdmin(loginUser);
        List<QuestionListItemDto> unsent = new ArrayList<>();
        List<QuestionListItemDto> sent = new ArrayList<>();
        List<QuestionListItemDto> unrecorded = new ArrayList<>();
        for (QuestionListItemDto item : questionRepository.getRequestedListItems(admin ? null : loginUser.getId())) {
            if (item.getRequestId() == null) {
                unrecorded.add(item);
            } else if (item.getReviewedAt() == null) {
                unsent.add(item);
            } else {
                sent.add(item);
            }
        }

        List<RequestedQuestionGroupViewModel> groups = new ArrayList<>();
        unsent.stream()
                .collect(Collectors.groupingBy(QuestionListItemDto::getRequestId, LinkedHashMap::new, Collectors.toList()))
                .values().forEach(items -> groups.add(toUnsentGroup(items, admin)));
        if (!sent.isEmpty()) {
            groups.add(toGroup("結果を送信済みの問題", sent, admin));
        }
        if (!unrecorded.isEmpty()) {
            groups.add(toGroup("リクエストの記録がない問題", unrecorded, admin));
        }
        return groups;
    }

    // 結果が未送信のリクエスト1件分。送信できるのは管理者だけなので、送信に使う値は管理者にだけ渡す
    private RequestedQuestionGroupViewModel toUnsentGroup(List<QuestionListItemDto> items, boolean admin) {
        QuestionListItemDto first = items.get(0);
        RequestedQuestionGroupViewModel group = toGroup(
                formatDateTime(first.getRequestedAt()) + " のリクエスト（" + items.size() + "問）", items, admin);
        group.setDescription(first.getRequestDescription());
        if (admin) {
            group.setSendRequestId(first.getRequestId());
            // 送信のときの確認（RequestService#sendReviewResult）と同じく、許可と拒否以外は未判断とみなす
            group.setRemainingCount((int) items.stream()
                    .filter(item -> decisionLabel(item.getQuestionStatus()) == null).count());
        }
        return group;
    }

    private RequestedQuestionGroupViewModel toGroup(String title, List<QuestionListItemDto> items, boolean admin) {
        RequestedQuestionGroupViewModel group = new RequestedQuestionGroupViewModel();
        group.setTitle(title);
        group.setQuestions(items.stream().map(item -> toRequestedItemViewModel(item, admin)).toList());
        return group;
    }

    // 送信前の判断と理由は、問題詳細と同じく管理者以外には渡さない
    private QuestionListItemViewModel toRequestedItemViewModel(QuestionListItemDto item, boolean admin) {
        boolean reviewVisible = admin || item.getReviewedAt() != null;
        QuestionListItemViewModel viewModel = toListItemViewModel(item);
        viewModel.setStatusLabel(reviewVisible ? requestedStatusLabel(item.getQuestionStatus()) : "判定待ち");
        viewModel.setReviewReason(reviewVisible ? item.getReviewReason() : null);
        return viewModel;
    }

    // questionStatus は、リクエストに入ったことがなければ null
    private String requestedStatusLabel(String questionStatus) {
        if ("pending".equals(questionStatus)) {
            return "保留";
        }
        String decision = questionStatus == null ? null : decisionLabel(questionStatus);
        return decision == null ? "判定待ち" : decision;
    }

    // 編集と削除ができるかも入れる。仮保存の問題は大会にも承認待ちのリクエストにも入らないので、削除は権限だけで決まる
    private QuestionListItemViewModel toOperableItemViewModel(QuestionListItemDto item, boolean approved,
                                                              LoginUserDetails loginUser) {
        QuestionListItemViewModel viewModel = toListItemViewModel(item);
        boolean hasRole = hasEditRole(approved, item.getCreatedUserId(), loginUser);
        viewModel.setEditable(hasRole && !item.isInStartedTournament());
        viewModel.setDeletable(hasRole && !item.isInUpcomingTournament());
        return viewModel;
    }

    private QuestionListItemViewModel toListItemViewModel(QuestionListItemDto item) {
        QuestionListItemViewModel viewModel = new QuestionListItemViewModel();
        viewModel.setId(item.getId());
        viewModel.setName(item.getName());
        viewModel.setManagementName(item.getManagementName());
        viewModel.setCreatedUserName(item.getCreatedUserName());
        viewModel.setDifficultyName(item.getDifficultyName());
        viewModel.setStatementSummary(item.getStatementSummary());
        return viewModel;
    }

    // 問題詳細の画面に渡す、問題の内容、今の状態、チェックリクエストの履歴を返す。
    // 見られる人は問題一覧と同じで、承認済みは大会運営と管理者の全員、それ以外は管理者と作成者だけ
    public QuestionDetailViewModel getQuestionDetail(int id, LoginUserDetails loginUser) {
        Question question = questionRepository.getQuestionById(id);
        if (question == null || question.isDeleted()) {
            throw new QuestionNotFoundException("問題が見つかりません");
        }
        boolean admin = isAdmin(loginUser);
        if (!question.isApproved() && !admin && question.getCreatedUserId() != loginUser.getId()) {
            throw new QuestionViewNotAllowedException("この問題を見る権限がありません");
        }

        Difficulty difficulty = difficultyRepository.getDifficultyById(question.getDifficulty());
        List<QuestionRequestHistoryDto> history = requestRepository.getRequestHistory(id);
        QuestionRequestHistoryDto latest = history.isEmpty() ? null : history.get(0);

        QuestionDetailViewModel viewModel = new QuestionDetailViewModel();
        viewModel.setId(question.getId());
        viewModel.setName(question.getName());
        viewModel.setDifficultyName(difficulty.getName());
        viewModel.setEstimatedDuration(difficulty.getEstimatedDuration());
        viewModel.setStatement(question.getStatement());
        viewModel.setExplanationInput(question.getExplanationInput());
        viewModel.setExplanationOutput(question.getExplanationOutput());
        viewModel.setNotes(question.getNotes());
        viewModel.setSections(sectionRepository.getSectionsByQuestionId(id).stream()
                .map(this::toSectionViewModel).toList());
        viewModel.setImages(questionImageRepository.getQuestionImagesByQuestionId(id).stream()
                .map(this::toImageViewModel).toList());
        viewModel.setTestcases(testcaseRepository.getTestcasesByQuestionId(id).stream()
                .map(this::toTestcaseViewModel).toList());
        viewModel.setModelAnswers(modelAnswerRepository.getModelAnswersByQuestionId(id).stream()
                .map(this::toModelAnswerViewModel).toList());
        viewModel.setRequestHistory(history.stream()
                .map(h -> toHistoryViewModel(h, admin)).toList());
        setStatus(viewModel, question, latest, admin);
        boolean hasRole = hasEditRole(question.isApproved(), question.getCreatedUserId(), loginUser);
        viewModel.setEditable(hasRole && !questionRepository.isQuestionInStartedTournament(id));
        viewModel.setDeletable(hasRole && !(question.isApproved()
                ? questionRepository.isQuestionInUpcomingTournament(id)
                : questionRepository.isQuestionAwaitingReview(id)));
        if (admin && latest != null && latest.getReviewedAt() == null) {
            viewModel.setReviewRequestId(latest.getRequestId());
            viewModel.setReviewDecisionLabel(decisionLabel(latest.getQuestionStatus()));
            viewModel.setReviewReason(latest.getReviewReason());
        }
        return viewModel;
    }

    // 今の状態を、承認済み → 下書き → 最新のリクエストの順に決める。latest は、リクエストを送ったことがなければ null。
    // 送信前の判断は、管理者以外には「判定待ち」としか伝えない
    private void setStatus(QuestionDetailViewModel viewModel, Question question,
                           QuestionRequestHistoryDto latest, boolean admin) {
        if (question.isApproved()) {
            viewModel.setStatusLabel("承認済み");
            viewModel.setStatusDescription("大会に出題できる問題です。");
            return;
        }
        if (question.isDraft() || latest == null) {
            viewModel.setStatusLabel("下書き");
            viewModel.setStatusDescription("まだチェックリクエストを送っていない問題です。");
            return;
        }
        boolean sent = latest.getReviewedAt() != null;
        if (latest.getQuestionStatus().equals("pending") && (sent || admin)) {
            viewModel.setStatusLabel("未承認（保留）");
            viewModel.setStatusDescription("管理者が判断を保留している問題です。");
        } else if (latest.getQuestionStatus().equals("not_approved") && sent) {
            viewModel.setStatusLabel("未承認（拒否）");
            viewModel.setStatusDescription("拒否の理由と修正依頼は、リクエスト履歴で確認できます。");
        } else {
            viewModel.setStatusLabel("未承認（判定待ち）");
            if (!admin) {
                viewModel.setStatusDescription("管理者の確認を待っている問題です。");
            } else if (decisionLabel(latest.getQuestionStatus()) == null) {
                viewModel.setStatusDescription("大会運営から確認を依頼された問題です。内容を確認して、判定してください。");
            } else {
                viewModel.setStatusDescription("判断を保存済みです。結果を送信するまでは変えられます。");
            }
        }
    }

    // 許可でも拒否でもなければ null
    private String decisionLabel(String questionStatus) {
        return switch (questionStatus) {
            case "approved" -> "許可";
            case "not_approved" -> "拒否";
            default -> null;
        };
    }

    private SectionViewModel toSectionViewModel(Section section) {
        SectionViewModel viewModel = new SectionViewModel();
        viewModel.setName(section.getName());
        viewModel.setContent(section.getContent());
        return viewModel;
    }

    private QuestionImageViewModel toImageViewModel(QuestionImage image) {
        QuestionImageViewModel viewModel = new QuestionImageViewModel();
        viewModel.setName(image.getName());
        viewModel.setTitle(image.getTitle());
        return viewModel;
    }

    private TestcaseViewModel toTestcaseViewModel(Testcase testcase) {
        TestcaseViewModel viewModel = new TestcaseViewModel();
        viewModel.setStdin(testcase.getStdin());
        viewModel.setExpectedOutput(testcase.getExpectedOutput());
        viewModel.setSample(testcase.isSample());
        return viewModel;
    }

    private ModelAnswerViewModel toModelAnswerViewModel(ModelAnswer modelAnswer) {
        ModelAnswerViewModel viewModel = new ModelAnswerViewModel();
        viewModel.setLanguageId(modelAnswer.getLanguageId());
        viewModel.setLanguageName(languageRepository.getLanguageById(modelAnswer.getLanguageId()).getName());
        viewModel.setAnswer(modelAnswer.getAnswer());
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

    // 入力チェックのあと、問題・セクション・テストケース・模範解答・画像を保存し、作った問題の id を返す
    @Transactional
    public int createQuestion(QuestionForm form, LoginUserDetails loginUser) {
        List<SectionForm> sections = nonEmptySections(form.getSections());
        List<TestcaseForm> testcases = nonEmptyTestcases(form.getTestcases());
        List<ModelAnswerForm> modelAnswers = nonEmptyModelAnswers(form.getModelAnswers());

        validateQuestion(form, null);
        validateSections(sections);
        validateTestcases(testcases);
        validateModelAnswers(modelAnswers);
        List<ImageData> images = validateImages(form.getImages(), 0);

        Question question = toQuestion(form);
        question.setCreatedUserId(loginUser.getId());
        questionRepository.insertQuestion(question);
        int questionId = question.getId();

        insertChildren(questionId, sections, testcases, modelAnswers, loginUser);
        saveImages(images, questionId, loginUser);
        return questionId;
    }

    // 編集の画面に出す、今の値を入れたフォームを返す。画像は今あるものを残すので、フォームには入れない
    public QuestionForm getQuestionForm(int id, LoginUserDetails loginUser) {
        Question question = questionRepository.getQuestionById(id);
        checkEditable(question, loginUser);

        QuestionForm form = new QuestionForm();
        form.setName(question.getName());
        form.setManagementName(question.getManagementName());
        form.setDifficulty(question.getDifficulty());
        form.setNotes(question.getNotes());
        form.setStatement(question.getStatement());
        form.setExplanationInput(question.getExplanationInput());
        form.setExplanationOutput(question.getExplanationOutput());
        for (Section section : sectionRepository.getSectionsByQuestionId(id)) {
            SectionForm sectionForm = new SectionForm();
            sectionForm.setName(section.getName());
            sectionForm.setContent(section.getContent());
            form.getSections().add(sectionForm);
        }
        for (Testcase testcase : testcaseRepository.getTestcasesByQuestionId(id)) {
            TestcaseForm testcaseForm = new TestcaseForm();
            testcaseForm.setStdin(testcase.getStdin());
            testcaseForm.setExpectedOutput(testcase.getExpectedOutput());
            testcaseForm.setSample(testcase.isSample());
            form.getTestcases().add(testcaseForm);
        }
        for (ModelAnswer modelAnswer : modelAnswerRepository.getModelAnswersByQuestionId(id)) {
            ModelAnswerForm modelAnswerForm = new ModelAnswerForm();
            modelAnswerForm.setLanguageId(modelAnswer.getLanguageId());
            modelAnswerForm.setAnswer(modelAnswer.getAnswer());
            form.getModelAnswers().add(modelAnswerForm);
        }
        return form;
    }

    // 権限を確かめてから入力をチェックし、問題を更新して、セクション・テストケース・模範解答を入れ直す。
    // 画像は今あるものを残し、選んだものを足す。問題の状態（下書き・承認済みなど）は変えない
    @Transactional
    public void updateQuestion(int id, QuestionForm form, LoginUserDetails loginUser) {
        checkEditable(questionRepository.getQuestionByIdForUpdate(id), loginUser);

        List<SectionForm> sections = nonEmptySections(form.getSections());
        List<TestcaseForm> testcases = nonEmptyTestcases(form.getTestcases());
        List<ModelAnswerForm> modelAnswers = nonEmptyModelAnswers(form.getModelAnswers());
        int existingImageCount = questionImageRepository.countQuestionImagesByQuestionId(id);
        List<ImageData> images;
        try {
            validateQuestion(form, id);
            validateSections(sections);
            validateTestcases(testcases);
            validateModelAnswers(modelAnswers);
            images = validateImages(form.getImages(), existingImageCount);
        } catch (InvalidQuestionInputException e) {
            // 登録の画面ではなく編集の画面へ戻すため、問題の id を持つ例外にする
            throw new InvalidQuestionEditInputException(id, e.getMessage());
        }

        Question question = toQuestion(form);
        question.setId(id);
        question.setUpdatedUserId(loginUser.getId());
        if (questionRepository.updateQuestion(question, isAdmin(loginUser)) == 0) {
            // 確認の後で状態が変わったとき（大会が始まったなど）。当てはまる例外を投げるために確認をやり直す
            checkEditable(questionRepository.getQuestionByIdForUpdate(id), loginUser);
            throw new IllegalStateException("問題を更新できませんでした: " + id);
        }

        sectionRepository.deleteSectionsByQuestionId(id);
        testcaseRepository.deleteTestcasesByQuestionId(id);
        modelAnswerRepository.deleteModelAnswersByQuestionId(id);
        insertChildren(id, sections, testcases, modelAnswers, loginUser);
        saveImages(images, id, loginUser);
    }

    // 見つからない → 権限（承認済みは管理者だけ、未承認は作成者だけ）→ 開催中・終了した大会で出題したか、の順に調べる
    private void checkEditable(Question question, LoginUserDetails loginUser) {
        if (question == null || question.isDeleted()) {
            throw new QuestionNotFoundException("問題が見つかりません");
        }
        if (!hasEditRole(question.isApproved(), question.getCreatedUserId(), loginUser)) {
            throw new QuestionEditNotAllowedException("この問題を編集する権限がありません");
        }
        if (questionRepository.isQuestionInStartedTournament(question.getId())) {
            throw new QuestionEditNotAllowedException("開催中または終了した大会で出題した問題は編集できません");
        }
    }

    // 承認済みは管理者だけ、未承認は作成者だけが編集・削除できる
    private boolean hasEditRole(boolean approved, int createdUserId, LoginUserDetails loginUser) {
        return approved ? isAdmin(loginUser) : createdUserId == loginUser.getId();
    }

    private boolean isAdmin(LoginUserDetails loginUser) {
        return loginUser.getRole().equals("ADMIN");
    }

    private Question toQuestion(QuestionForm form) {
        Question question = new Question();
        question.setName(form.getName());
        question.setManagementName(normalizeManagementName(form.getManagementName()));
        question.setDifficulty(form.getDifficulty());
        question.setNotes(form.getNotes());
        question.setStatement(form.getStatement());
        question.setExplanationInput(form.getExplanationInput());
        question.setExplanationOutput(form.getExplanationOutput());
        return question;
    }

    private void insertChildren(int questionId, List<SectionForm> sections, List<TestcaseForm> testcases,
                                List<ModelAnswerForm> modelAnswers, LoginUserDetails loginUser) {
        int order = 1;
        for (SectionForm sectionForm : sections) {
            Section section = new Section();
            section.setQuestionId(questionId);
            section.setName(sectionForm.getName());
            section.setContent(sectionForm.getContent());
            section.setDisplayOrder(order++);
            sectionRepository.insertSection(section);
        }

        order = 1;
        for (TestcaseForm testcaseForm : testcases) {
            Testcase testcase = new Testcase();
            testcase.setQuestionId(questionId);
            // 標準入力がなければ NULL
            testcase.setStdin(isBlank(testcaseForm.getStdin()) ? null : toLf(testcaseForm.getStdin()));
            testcase.setExpectedOutput(toLf(testcaseForm.getExpectedOutput()));
            testcase.setSample(testcaseForm.isSample());
            testcase.setDisplayOrder(order++);
            testcaseRepository.insertTestcase(testcase);
        }

        for (ModelAnswerForm modelAnswerForm : modelAnswers) {
            ModelAnswer modelAnswer = new ModelAnswer();
            modelAnswer.setQuestionId(questionId);
            modelAnswer.setLanguageId(modelAnswerForm.getLanguageId());
            modelAnswer.setAnswer(toLf(modelAnswerForm.getAnswer()));
            modelAnswer.setCreatedUserId(loginUser.getId());
            modelAnswerRepository.insertModelAnswer(modelAnswer);
        }
    }

    // 問題を論理削除する。確認のあと、承認済みか未承認かに合わせた更新を、操作した人の id で発行する
    @Transactional
    public void deleteQuestion(int id, LoginUserDetails loginUser) {
        boolean approved = checkDeletable(id, loginUser);
        int updated = approved
                ? questionRepository.deleteApprovedQuestion(id, loginUser.getId())
                : questionRepository.deleteUnapprovedQuestion(id, loginUser.getId());
        if (updated == 0) {
            // 確認の後で状態が変わったとき。当てはまる例外を投げるために確認をやり直す
            checkDeletable(id, loginUser);
            throw new IllegalStateException("問題を削除できませんでした: " + id);
        }
    }

    // 見つからない → 承認済み（管理者か、開催前・開催中の大会で出題するか）→ 未承認（作成者か、承認待ちか）の順に調べる。
    // 承認済みなら true を返す
    private boolean checkDeletable(int id, LoginUserDetails loginUser) {
        Question question = questionRepository.getQuestionByIdForUpdate(id);
        if (question == null || question.isDeleted()) {
            throw new QuestionNotFoundException("問題が見つかりません");
        }
        if (question.isApproved()) {
            if (!loginUser.getRole().equals("ADMIN")) {
                throw new QuestionDeleteNotAllowedException("この問題を削除する権限がありません");
            }
            if (questionRepository.isQuestionInUpcomingTournament(id)) {
                throw new QuestionInUpcomingTournamentException("開催前または開催中の大会で出題する問題は削除できません");
            }
            return true;
        }
        if (question.getCreatedUserId() != loginUser.getId()) {
            throw new QuestionDeleteNotAllowedException("この問題を削除する権限がありません");
        }
        if (questionRepository.isQuestionAwaitingReview(id)) {
            throw new QuestionAwaitingReviewException("承認待ちの問題は削除できません");
        }
        return false;
    }

    public QuestionImageViewModel getQuestionImage(String name) {
        String message = "画像が見つかりません";
        try {
            if (!UUID.fromString(name).toString().equals(name)) {
                throw new QuestionImageNotFoundException(message);
            }
        } catch (IllegalArgumentException e) {
            throw new QuestionImageNotFoundException(message);
        }
        QuestionImage image = questionImageRepository.getQuestionImageByName(name);
        if (image == null) {
            throw new QuestionImageNotFoundException(message);
        }
        ImageType type = ImageType.fromMimetype(image.getMimetype())
                .orElseThrow(() -> new QuestionImageNotFoundException(message));
        byte[] content = imageFileStorage.load(name + "." + type.getExtension())
                .orElseThrow(() -> new QuestionImageNotFoundException(message));
        QuestionImageViewModel viewModel = new QuestionImageViewModel();
        viewModel.setMimetype(type.getMimetype());
        viewModel.setContent(content);
        return viewModel;
    }

    // 画像の内容と判定した形式。入力チェックで読んだものを、保存で使い回す
    private record ImageData(String title, byte[] content, ImageType type) {
    }

    private void saveImages(List<ImageData> images, int questionId, LoginUserDetails loginUser) {
        List<String> writtenFiles = new ArrayList<>();
        try {
            for (ImageData image : images) {
                String name = UUID.randomUUID().toString();
                while (questionImageRepository.existsQuestionImageByName(name)) {
                    name = UUID.randomUUID().toString();
                }
                QuestionImage row = new QuestionImage();
                row.setQuestionId(questionId);
                row.setName(name);
                row.setTitle(image.title());
                row.setMimetype(image.type().getMimetype());
                row.setCreatedUserId(loginUser.getId());
                questionImageRepository.insertQuestionImage(row);

                String fileName = name + "." + image.type().getExtension();
                imageFileStorage.save(fileName, image.content());
                writtenFiles.add(fileName);
            }
        } catch (RuntimeException e) {
            // 書いたファイルを消してから投げ直す。DB はロールバックに任せる
            for (String written : writtenFiles) {
                try {
                    imageFileStorage.delete(written);
                } catch (RuntimeException deleteError) {
                    e.addSuppressed(deleteError);
                }
            }
            throw e;
        }
    }

    // editingId は編集中の問題の id。登録では null。編集では、自分以外に同じ名前の問題があるかを調べる
    private void validateQuestion(QuestionForm form, Integer editingId) {
        if (isBlank(form.getName())) {
            throw new InvalidQuestionInputException("問題名を入力してください");
        }
        if (length(form.getName()) > NAME_MAX_LENGTH) {
            throw new InvalidQuestionInputException("問題名は" + NAME_MAX_LENGTH + "文字以内で入力してください");
        }
        boolean duplicated = editingId == null
                ? questionRepository.existsQuestionByName(form.getName())
                : questionRepository.existsOtherQuestionByName(form.getName(), editingId);
        if (duplicated) {
            throw new InvalidQuestionInputException("この問題名はすでに使われています");
        }
        String managementName = normalizeManagementName(form.getManagementName());
        if (managementName != null && length(managementName) > NAME_MAX_LENGTH) {
            throw new InvalidQuestionInputException("管理用の名称は" + NAME_MAX_LENGTH + "文字以内で入力してください");
        }
        if (form.getDifficulty() == null) {
            throw new InvalidQuestionInputException("難易度を選択してください");
        }
        if (difficultyRepository.getDifficultyById(form.getDifficulty()) == null) {
            throw new InvalidQuestionInputException("選択した難易度が存在しません");
        }
        validateText("問題文", form.getStatement());
        validateText("入力の説明", form.getExplanationInput());
        validateText("出力の説明", form.getExplanationOutput());
    }

    // 前後の空白を除く。未入力と空白だけの入力は null にする
    private String normalizeManagementName(String value) {
        return isBlank(value) ? null : value.strip();
    }

    private void validateText(String label, String value) {
        if (isBlank(value)) {
            throw new InvalidQuestionInputException(label + "を入力してください");
        }
        if (length(value) > TEXT_MAX_LENGTH) {
            throw new InvalidQuestionInputException(label + "は" + TEXT_MAX_LENGTH + "文字以内で入力してください");
        }
    }

    private void validateSections(List<SectionForm> sections) {
        for (SectionForm section : sections) {
            if (isBlank(section.getName())) {
                throw new InvalidQuestionInputException("セクションの名前を入力してください");
            }
            validateText("セクションの内容", section.getContent());
        }
    }

    // 各行の期待出力 → 入力例と出力例（サンプル）が2つ以上 → 採点用（サンプルでない）が1つ以上、の順に調べる
    private void validateTestcases(List<TestcaseForm> testcases) {
        for (TestcaseForm testcase : testcases) {
            if (isBlank(testcase.getExpectedOutput())) {
                throw new InvalidQuestionInputException("テストケースの期待出力を入力してください");
            }
        }
        long sampleCount = testcases.stream().filter(TestcaseForm::isSample).count();
        if (sampleCount < 2) {
            throw new InvalidQuestionInputException("入力例と出力例を2つ以上入力してください");
        }
        if (testcases.size() - sampleCount < 1) {
            throw new InvalidQuestionInputException("採点用のテストケースを1つ以上入力してください");
        }
    }

    private void validateModelAnswers(List<ModelAnswerForm> modelAnswers) {
        if (modelAnswers.isEmpty()) {
            throw new InvalidQuestionInputException("模範解答を入力してください");
        }
        if (modelAnswers.size() > 1) {
            throw new InvalidQuestionInputException("模範解答は1つにしてください");
        }
        Integer languageId = modelAnswers.get(0).getLanguageId();
        if (languageId == null || languageRepository.getLanguageById(languageId) == null) {
            throw new InvalidQuestionInputException("模範解答の言語を選択してください");
        }
    }

    // existingCount は問題にすでにある画像の枚数。登録では 0
    private List<ImageData> validateImages(List<MultipartFile> files, int existingCount) {
        List<MultipartFile> given = files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();
        if (existingCount + given.size() > IMAGE_MAX_COUNT) {
            throw new InvalidQuestionInputException("画像は" + IMAGE_MAX_COUNT + "枚まで登録できます");
        }
        List<ImageData> images = new ArrayList<>();
        for (MultipartFile file : given) {
            String title = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            if (file.getSize() > IMAGE_MAX_BYTES) {
                throw new InvalidQuestionInputException("画像は1枚5MB以内にしてください: " + title);
            }
            byte[] content;
            try {
                content = file.getBytes();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            ImageType type = imageFileStorage.detectImageType(content)
                    .orElseThrow(() -> new InvalidQuestionInputException(
                            "画像は JPEG、PNG、GIF、WebP のいずれかにしてください: " + title));
            if (length(title) > NAME_MAX_LENGTH) {
                throw new InvalidQuestionInputException("画像のファイル名は" + NAME_MAX_LENGTH + "文字以内にしてください");
            }
            images.add(new ImageData(title, content, type));
        }
        return images;
    }

    // すべて空の行（null を含む）は、送られていないものとして取り除く
    private List<SectionForm> nonEmptySections(List<SectionForm> sections) {
        return sections.stream()
                .filter(Objects::nonNull)
                .filter(s -> !(isBlank(s.getName()) && isBlank(s.getContent())))
                .toList();
    }

    private List<TestcaseForm> nonEmptyTestcases(List<TestcaseForm> testcases) {
        return testcases.stream()
                .filter(Objects::nonNull)
                .filter(t -> !(isBlank(t.getStdin()) && isBlank(t.getExpectedOutput())))
                .toList();
    }

    private List<ModelAnswerForm> nonEmptyModelAnswers(List<ModelAnswerForm> modelAnswers) {
        return modelAnswers.stream()
                .filter(Objects::nonNull)
                .filter(m -> !isBlank(m.getAnswer()))
                .toList();
    }

    // 画面のフォームは改行を CRLF で送る。試し実行（LF で送る）と採点で結果が変わらないよう、LF にそろえる
    private String toLf(String value) {
        return value.replace("\r\n", "\n");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // PostgreSQL の char_length に合わせ、コードポイントで数える
    private int length(String value) {
        return value.codePointCount(0, value.length());
    }
}
