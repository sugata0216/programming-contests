package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionListItemDto;
import com.example.programmingcontests.dto.QuestionRequestHistoryDto;
import com.example.programmingcontests.dto.QuestionTournamentDto;
import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.entity.ModelAnswer;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.QuestionImage;
import com.example.programmingcontests.entity.Section;
import com.example.programmingcontests.entity.Testcase;
import com.example.programmingcontests.entity.User;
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
import com.example.programmingcontests.viewmodel.QuestionDetailViewModel;
import com.example.programmingcontests.viewmodel.QuestionImageViewModel;
import com.example.programmingcontests.viewmodel.QuestionListItemViewModel;
import com.example.programmingcontests.viewmodel.QuestionTournamentViewModel;
import com.example.programmingcontests.viewmodel.RequestedQuestionGroupViewModel;
import com.example.programmingcontests.viewmodel.QuestionRequestHistoryViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.mock.web.MockMultipartFile;

import java.io.UncheckedIOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class QuestionServiceTest {
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    private QuestionRepository questionRepository;
    private SectionRepository sectionRepository;
    private TestcaseRepository testcaseRepository;
    private ModelAnswerRepository modelAnswerRepository;
    private QuestionImageRepository questionImageRepository;
    private DifficultyRepository difficultyRepository;
    private LanguageRepository languageRepository;
    private RequestRepository requestRepository;
    private ImageFileStorage imageFileStorage;
    private QuestionService questionService;

    @BeforeEach
    void setUp() {
        questionRepository = mock(QuestionRepository.class);
        sectionRepository = mock(SectionRepository.class);
        testcaseRepository = mock(TestcaseRepository.class);
        modelAnswerRepository = mock(ModelAnswerRepository.class);
        questionImageRepository = mock(QuestionImageRepository.class);
        difficultyRepository = mock(DifficultyRepository.class);
        languageRepository = mock(LanguageRepository.class);
        requestRepository = mock(RequestRepository.class);
        imageFileStorage = mock(ImageFileStorage.class);
        questionService = new QuestionService(questionRepository, sectionRepository, testcaseRepository,
                modelAnswerRepository, questionImageRepository, difficultyRepository, languageRepository,
                requestRepository, imageFileStorage);

        when(difficultyRepository.getDifficultyById(1)).thenReturn(new Difficulty());
        when(languageRepository.getLanguageById(1)).thenReturn(new Language());
        when(languageRepository.getLanguageById(2)).thenReturn(new Language());
        doAnswer(invocation -> {
            Question question = invocation.getArgument(0);
            question.setId(10);
            return null;
        }).when(questionRepository).insertQuestion(any(Question.class));
        when(imageFileStorage.detectImageType(any(byte[].class))).thenAnswer(invocation -> {
            byte[] content = invocation.getArgument(0);
            return content.length > 0 && content[0] == (byte) 0x89 ? Optional.of(ImageType.PNG) : Optional.empty();
        });
    }

    private LoginUserDetails admin() {
        User user = new User();
        user.setId(1);
        user.setAdmin(true);
        return new LoginUserDetails(user);
    }

    private LoginUserDetails organizer() {
        User user = new User();
        user.setId(2);
        user.setOrganizer(true);
        return new LoginUserDetails(user);
    }

    private QuestionListItemDto listItem(String questionStatus, String reason, boolean sent) {
        QuestionListItemDto item = new QuestionListItemDto();
        item.setId(3);
        item.setName("問題3");
        item.setDifficultyName("中級");
        item.setQuestionStatus(questionStatus);
        item.setReviewReason(reason);
        item.setReviewedAt(sent ? OffsetDateTime.parse("2026-12-16T15:05:00Z") : null);
        return item;
    }

    @Test
    void 承認済みは検索の条件だけで絞り込む() {
        QuestionListItemDto item = listItem(null, null, false);
        item.setStatementSummary("問題文");
        when(questionRepository.getApprovedListItems("問題", 2)).thenReturn(List.of(item));

        List<QuestionListItemViewModel> items = questionService.getApprovedQuestions(" 問題 ", 2, organizer());

        assertEquals(1, items.size());
        assertEquals(3, items.get(0).getId());
        assertEquals("問題3", items.get(0).getName());
        assertEquals("中級", items.get(0).getDifficultyName());
        assertEquals("問題文", items.get(0).getStatementSummary());
    }

    @Test
    void 検索の条件がなければ承認済みを絞り込まない() {
        questionService.getApprovedQuestions(null, null, admin());

        verify(questionRepository).getApprovedListItems("", null);
    }

    private QuestionTournamentDto usedBy(int questionId, int tournamentId, String status, boolean published) {
        QuestionTournamentDto tournament = new QuestionTournamentDto();
        tournament.setQuestionId(questionId);
        tournament.setTournamentId(tournamentId);
        tournament.setTournamentName("大会" + tournamentId);
        tournament.setStatus(status);
        tournament.setPublished(published);
        return tournament;
    }

    @Test
    void 承認済みには問題ごとに使う大会と状態を渡す() {
        QuestionListItemDto used = listItem(null, null, false);
        QuestionListItemDto unused = listItem(null, null, false);
        unused.setId(4);
        when(questionRepository.getApprovedListItems("", null)).thenReturn(List.of(used, unused));
        when(questionRepository.getQuestionTournaments()).thenReturn(List.of(usedBy(3, 14, "before", false),
                usedBy(3, 13, "before", true), usedBy(99, 20, "ongoing", true),
                usedBy(3, 12, "ongoing", true), usedBy(3, 11, "after", true)));

        List<QuestionListItemViewModel> items = questionService.getApprovedQuestions(null, null, organizer());

        List<QuestionTournamentViewModel> tournaments = items.get(0).getTournaments();
        assertEquals(List.of(14, 13, 12, 11), tournaments.stream().map(QuestionTournamentViewModel::getId).toList());
        assertEquals("大会14", tournaments.get(0).getName());
        assertEquals(List.of("下書き", "公開済み", "開催中", "終了"),
                tournaments.stream().map(QuestionTournamentViewModel::getStatusLabel).toList());
        assertTrue(items.get(1).getTournaments().isEmpty());
    }

    @Test
    void どのタブにも管理用の名称と作成者を渡す() {
        QuestionListItemDto item = listItem("not_reviewed", null, false);
        item.setManagementName("2027年夏作成");
        item.setCreatedUserName("山田");
        when(questionRepository.getApprovedListItems("", null)).thenReturn(List.of(item));
        when(questionRepository.getDraftListItems(2)).thenReturn(List.of(item));
        when(questionRepository.getRequestedListItems(2)).thenReturn(List.of(item));

        for (QuestionListItemViewModel viewModel : List.of(
                questionService.getApprovedQuestions(null, null, organizer()).get(0),
                questionService.getDraftQuestions(organizer()).get(0),
                questionService.getRequestedQuestionGroups(organizer()).get(0).getQuestions().get(0))) {
            assertEquals("2027年夏作成", viewModel.getManagementName());
            assertEquals("山田", viewModel.getCreatedUserName());
        }
    }

    // admin() の id は 1、organizer() の id は 2
    private QuestionListItemDto listItemOf(int createdUserId, boolean inStartedTournament) {
        QuestionListItemDto item = listItem(null, null, false);
        item.setCreatedUserId(createdUserId);
        item.setInStartedTournament(inStartedTournament);
        return item;
    }

    private List<Boolean> editables(List<QuestionListItemViewModel> items) {
        return items.stream().map(QuestionListItemViewModel::isEditable).toList();
    }

    @Test
    void 承認済みは管理者だけが編集でき開催中か終了した大会で出題した問題は編集できない() {
        when(questionRepository.getApprovedListItems("", null))
                .thenReturn(List.of(listItemOf(2, false), listItemOf(1, false), listItemOf(2, true)));

        assertEquals(List.of(true, true, false), editables(questionService.getApprovedQuestions(null, null, admin())));
        assertEquals(List.of(false, false, false), editables(questionService.getApprovedQuestions(null, null, organizer())));
    }

    @Test
    void 仮保存は作成者だけが編集でき開催中か終了した大会で出題した問題は編集できない() {
        List<QuestionListItemDto> items = List.of(listItemOf(1, false), listItemOf(2, false), listItemOf(2, true));
        when(questionRepository.getDraftListItems(null)).thenReturn(items);
        when(questionRepository.getDraftListItems(2)).thenReturn(items);

        assertEquals(List.of(true, false, false), editables(questionService.getDraftQuestions(admin())));
        assertEquals(List.of(false, true, false), editables(questionService.getDraftQuestions(organizer())));
    }

    @Test
    void 問題詳細でも編集できる人と問題は編集の権限と同じ() {
        questionForDetail(2, false);
        assertTrue(questionService.getQuestionDetail(3, organizer()).isEditable());
        assertFalse(questionService.getQuestionDetail(3, admin()).isEditable());

        questionForDetail(2, true);
        assertFalse(questionService.getQuestionDetail(3, organizer()).isEditable());
        assertTrue(questionService.getQuestionDetail(3, admin()).isEditable());

        when(questionRepository.isQuestionInStartedTournament(3)).thenReturn(true);
        assertFalse(questionService.getQuestionDetail(3, admin()).isEditable());
    }

    private List<Boolean> deletables(List<QuestionListItemViewModel> items) {
        return items.stream().map(QuestionListItemViewModel::isDeletable).toList();
    }

    @Test
    void 承認済みは管理者だけが削除でき開催前か開催中の大会で出題する問題は削除できない() {
        QuestionListItemDto upcoming = listItemOf(1, false);
        upcoming.setInUpcomingTournament(true);
        // 終了した大会でだけ出題した問題は、編集できないが削除はできる
        when(questionRepository.getApprovedListItems("", null))
                .thenReturn(List.of(listItemOf(2, false), upcoming, listItemOf(2, true)));

        assertEquals(List.of(true, false, true), deletables(questionService.getApprovedQuestions(null, null, admin())));
        assertEquals(List.of(false, false, false), deletables(questionService.getApprovedQuestions(null, null, organizer())));
    }

    @Test
    void 仮保存は作成者だけが削除できる() {
        List<QuestionListItemDto> items = List.of(listItemOf(1, false), listItemOf(2, false));
        when(questionRepository.getDraftListItems(null)).thenReturn(items);
        when(questionRepository.getDraftListItems(2)).thenReturn(items);

        assertEquals(List.of(true, false), deletables(questionService.getDraftQuestions(admin())));
        assertEquals(List.of(false, true), deletables(questionService.getDraftQuestions(organizer())));
    }

    @Test
    void 問題詳細でも削除できる人と問題は削除の権限と同じ() {
        questionForDetail(2, false);
        assertTrue(questionService.getQuestionDetail(3, organizer()).isDeletable());
        assertFalse(questionService.getQuestionDetail(3, admin()).isDeletable());
        when(questionRepository.isQuestionAwaitingReview(3)).thenReturn(true);
        assertFalse(questionService.getQuestionDetail(3, organizer()).isDeletable());

        questionForDetail(2, true);
        assertFalse(questionService.getQuestionDetail(3, organizer()).isDeletable());
        assertTrue(questionService.getQuestionDetail(3, admin()).isDeletable());
        when(questionRepository.isQuestionInUpcomingTournament(3)).thenReturn(true);
        assertFalse(questionService.getQuestionDetail(3, admin()).isDeletable());
    }

    @Test
    void 管理者の仮保存は全員分() {
        when(questionRepository.getDraftListItems(null)).thenReturn(List.of(listItem(null, null, false)));

        assertEquals("問題3", questionService.getDraftQuestions(admin()).get(0).getName());
        verify(questionRepository, only()).getDraftListItems(null);
    }

    @Test
    void 大会運営の仮保存は自分の分だけ() {
        when(questionRepository.getDraftListItems(2)).thenReturn(List.of(listItem(null, null, false)));

        assertEquals("問題3", questionService.getDraftQuestions(organizer()).get(0).getName());
        verify(questionRepository, only()).getDraftListItems(2);
    }

    private QuestionListItemDto requestedItem(Integer requestId, String questionStatus, String reason, boolean sent) {
        QuestionListItemDto item = listItem(questionStatus, reason, sent);
        item.setRequestId(requestId);
        if (requestId != null) {
            item.setRequestedAt(OffsetDateTime.parse("2026-12-10T00:00:00Z"));
            item.setRequestDescription("説明" + requestId);
        }
        return item;
    }

    private List<String> statusLabels(RequestedQuestionGroupViewModel group) {
        return group.getQuestions().stream().map(QuestionListItemViewModel::getStatusLabel).toList();
    }

    @Test
    void 管理者のリクエスト済みは未送信をリクエストごとに分け送信前の判断と残りの数も渡す() {
        when(questionRepository.getRequestedListItems(null)).thenReturn(List.of(
                requestedItem(20, "approved", null, false), requestedItem(20, "not_approved", "直してください", false),
                requestedItem(10, "not_reviewed", null, false), requestedItem(10, "pending", null, false),
                requestedItem(10, "approved", null, false),
                requestedItem(5, "not_approved", "前の理由", true), requestedItem(6, "pending", null, true),
                requestedItem(null, null, null, false)));

        List<RequestedQuestionGroupViewModel> groups = questionService.getRequestedQuestionGroups(admin());

        assertEquals(List.of("2026/12/10(木) 09:00 のリクエスト（2問）", "2026/12/10(木) 09:00 のリクエスト（3問）",
                        "結果を送信済みの問題", "リクエストの記録がない問題"),
                groups.stream().map(RequestedQuestionGroupViewModel::getTitle).toList());
        assertEquals(20, groups.get(0).getSendRequestId());
        assertEquals("説明20", groups.get(0).getDescription());
        assertEquals(0, groups.get(0).getRemainingCount());
        assertEquals(List.of("許可", "拒否"), statusLabels(groups.get(0)));
        assertEquals("直してください", groups.get(0).getQuestions().get(1).getReviewReason());
        assertEquals(10, groups.get(1).getSendRequestId());
        assertEquals(2, groups.get(1).getRemainingCount());
        assertEquals(List.of("判定待ち", "保留", "許可"), statusLabels(groups.get(1)));
        assertNull(groups.get(2).getSendRequestId());
        assertNull(groups.get(2).getDescription());
        assertEquals(List.of("拒否", "保留"), statusLabels(groups.get(2)));
        assertNull(groups.get(3).getSendRequestId());
        assertEquals(List.of("判定待ち"), statusLabels(groups.get(3)));
        verify(questionRepository, only()).getRequestedListItems(null);
    }

    @Test
    void 大会運営のリクエスト済みは自分の分だけで送信前の判断と送信に使う値を渡さない() {
        when(questionRepository.getRequestedListItems(2)).thenReturn(List.of(
                requestedItem(20, "approved", null, false), requestedItem(20, "not_approved", "直してください", false),
                requestedItem(20, "pending", null, false), requestedItem(5, "not_approved", "直してください", true)));

        List<RequestedQuestionGroupViewModel> groups = questionService.getRequestedQuestionGroups(organizer());

        assertEquals(2, groups.size());
        assertEquals("説明20", groups.get(0).getDescription());
        assertNull(groups.get(0).getSendRequestId());
        assertEquals(0, groups.get(0).getRemainingCount());
        assertEquals(List.of("判定待ち", "判定待ち", "判定待ち"), statusLabels(groups.get(0)));
        assertNull(groups.get(0).getQuestions().get(1).getReviewReason());
        assertEquals(List.of("拒否"), statusLabels(groups.get(1)));
        assertEquals("直してください", groups.get(1).getQuestions().get(0).getReviewReason());
        verify(questionRepository, only()).getRequestedListItems(2);
    }

    @Test
    void リクエスト済みの問題がなければ区切りもない() {
        when(questionRepository.getRequestedListItems(null)).thenReturn(List.of());

        assertTrue(questionService.getRequestedQuestionGroups(admin()).isEmpty());
    }

    private QuestionForm validForm() {
        QuestionForm form = new QuestionForm();
        form.setName("問題1");
        form.setDifficulty(1);
        form.setNotes("備考");
        form.setStatement("問題文");
        form.setExplanationInput("入力の説明");
        form.setExplanationOutput("出力の説明");
        form.getSections().add(section("名前", "内容"));
        form.getTestcases().add(testcase("1 2", "3", true));
        form.getTestcases().add(testcase("2 3", "5", true));
        form.getTestcases().add(testcase("4 5", "9", false));
        form.getModelAnswers().add(modelAnswer(1, "print(3)"));
        return form;
    }

    private SectionForm section(String name, String content) {
        SectionForm section = new SectionForm();
        section.setName(name);
        section.setContent(content);
        return section;
    }

    private TestcaseForm testcase(String stdin, String expectedOutput, boolean sample) {
        TestcaseForm testcase = new TestcaseForm();
        testcase.setStdin(stdin);
        testcase.setExpectedOutput(expectedOutput);
        testcase.setSample(sample);
        return testcase;
    }

    private ModelAnswerForm modelAnswer(Integer languageId, String answer) {
        ModelAnswerForm modelAnswer = new ModelAnswerForm();
        modelAnswer.setLanguageId(languageId);
        modelAnswer.setAnswer(answer);
        return modelAnswer;
    }

    private MockMultipartFile png(String fileName) {
        return new MockMultipartFile("images", fileName, "image/png", PNG);
    }

    private void assertInvalidWithMessage(QuestionForm form, String message) {
        InvalidQuestionInputException e = assertThrows(InvalidQuestionInputException.class,
                () -> questionService.createQuestion(form, admin()));
        assertEquals(message, e.getMessage());
        verify(questionRepository, never()).insertQuestion(any());
        verify(testcaseRepository, never()).insertTestcase(any());
    }

    private void assertInvalid(QuestionForm form) {
        assertThrows(InvalidQuestionInputException.class, () -> questionService.createQuestion(form, admin()));
        verify(questionRepository, never()).insertQuestion(any());
    }

    @Test
    void createQuestion_valid_savesAllRowsInOrder() {
        assertEquals(10, questionService.createQuestion(validForm(), organizer()));

        InOrder inOrder = inOrder(questionRepository, sectionRepository, testcaseRepository, modelAnswerRepository);
        ArgumentCaptor<Question> question = ArgumentCaptor.forClass(Question.class);
        ArgumentCaptor<Section> section = ArgumentCaptor.forClass(Section.class);
        ArgumentCaptor<Testcase> testcase = ArgumentCaptor.forClass(Testcase.class);
        ArgumentCaptor<ModelAnswer> modelAnswer = ArgumentCaptor.forClass(ModelAnswer.class);
        inOrder.verify(questionRepository).insertQuestion(question.capture());
        inOrder.verify(sectionRepository).insertSection(section.capture());
        inOrder.verify(testcaseRepository, times(3)).insertTestcase(testcase.capture());
        inOrder.verify(modelAnswerRepository).insertModelAnswer(modelAnswer.capture());
        assertEquals(2, question.getValue().getCreatedUserId());
        assertEquals(10, section.getValue().getQuestionId());
        assertEquals(1, section.getValue().getDisplayOrder());
        assertEquals(10, testcase.getAllValues().get(0).getQuestionId());
        assertEquals(1, testcase.getAllValues().get(0).getDisplayOrder());
        assertEquals(3, testcase.getAllValues().get(2).getDisplayOrder());
        assertTrue(testcase.getAllValues().get(0).isSample());
        assertTrue(testcase.getAllValues().get(1).isSample());
        assertFalse(testcase.getAllValues().get(2).isSample());
        assertEquals(10, modelAnswer.getValue().getQuestionId());
        assertEquals(2, modelAnswer.getValue().getCreatedUserId());
    }

    @Test
    void createQuestion_blankName_throws() {
        QuestionForm form = validForm();
        form.setName("  ");
        assertInvalid(form);
    }

    @Test
    void createQuestion_nameTooLong_throws() {
        QuestionForm form = validForm();
        form.setName("a".repeat(256));
        assertInvalid(form);
    }

    @Test
    void createQuestion_name255_ok() {
        QuestionForm form = validForm();
        form.setName("a".repeat(255));
        assertEquals(10, questionService.createQuestion(form, admin()));
    }

    @Test
    void createQuestion_duplicateName_throws() {
        when(questionRepository.existsQuestionByName("問題1")).thenReturn(true);
        assertInvalid(validForm());
    }

    private String savedManagementName(String input) {
        clearInvocations(questionRepository);
        QuestionForm form = validForm();
        form.setManagementName(input);
        questionService.createQuestion(form, admin());
        ArgumentCaptor<Question> captor = ArgumentCaptor.forClass(Question.class);
        verify(questionRepository).insertQuestion(captor.capture());
        return captor.getValue().getManagementName();
    }

    @Test
    void 管理用の名称は前後の空白を除き空白だけなら未入力として保存する() {
        assertEquals("2027年夏作成", savedManagementName(" 2027年夏作成\u3000"));
        assertNull(savedManagementName(null));
        assertNull(savedManagementName(""));
        assertNull(savedManagementName(" \u3000"));
    }

    @Test
    void 管理用の名称は255文字まででコードポイントで数える() {
        QuestionForm form = validForm();
        form.setManagementName("あ".repeat(256));
        assertInvalidWithMessage(form, "管理用の名称は255文字以内で入力してください");

        assertEquals("😀".repeat(255), savedManagementName("😀".repeat(255)));
    }

    @Test
    void createQuestion_noDifficulty_throws() {
        QuestionForm form = validForm();
        form.setDifficulty(null);
        assertInvalid(form);
    }

    @Test
    void createQuestion_unknownDifficulty_throws() {
        QuestionForm form = validForm();
        form.setDifficulty(99);
        assertInvalid(form);
    }

    @Test
    void createQuestion_blankStatement_throws() {
        QuestionForm form = validForm();
        form.setStatement("");
        assertInvalid(form);
    }

    @Test
    void createQuestion_statementTooLong_throws() {
        QuestionForm form = validForm();
        form.setStatement("a".repeat(50_000));
        assertInvalid(form);
    }

    @Test
    void createQuestion_statement49999_ok() {
        QuestionForm form = validForm();
        form.setStatement("a".repeat(49_999));
        assertEquals(10, questionService.createQuestion(form, admin()));
    }

    @Test
    void createQuestion_statementCountsCodePoints_ok() {
        QuestionForm form = validForm();
        form.setStatement("𠮷".repeat(49_999));
        assertEquals(10, questionService.createQuestion(form, admin()));
    }

    @Test
    void createQuestion_blankExplanationInput_throws() {
        QuestionForm form = validForm();
        form.setExplanationInput(" ");
        assertInvalid(form);
    }

    @Test
    void createQuestion_blankExplanationOutput_throws() {
        QuestionForm form = validForm();
        form.setExplanationOutput(null);
        assertInvalid(form);
    }

    @Test
    void createQuestion_noSections_ok() {
        QuestionForm form = validForm();
        form.getSections().clear();
        assertEquals(10, questionService.createQuestion(form, admin()));
        verify(sectionRepository, never()).insertSection(any());
    }

    @Test
    void createQuestion_sectionMissingContent_throws() {
        QuestionForm form = validForm();
        form.getSections().add(section("名前だけ", ""));
        assertInvalid(form);
    }

    @Test
    void createQuestion_noTestcases_throws() {
        QuestionForm form = validForm();
        form.getTestcases().clear();
        form.getTestcases().add(testcase("", "", true));
        assertInvalidWithMessage(form, "入力例と出力例を2つ以上入力してください");
    }

    @Test
    void createQuestion_onlyOneSample_throws() {
        QuestionForm form = validForm();
        form.getTestcases().clear();
        form.getTestcases().add(testcase("1 2", "3", true));
        form.getTestcases().add(testcase("4 5", "9", false));
        assertInvalidWithMessage(form, "入力例と出力例を2つ以上入力してください");
    }

    @Test
    void createQuestion_noJudgeTestcase_throws() {
        QuestionForm form = validForm();
        form.getTestcases().clear();
        form.getTestcases().add(testcase("1 2", "3", true));
        form.getTestcases().add(testcase("2 3", "5", true));
        assertInvalidWithMessage(form, "採点用のテストケースを1つ以上入力してください");
    }

    @Test
    void createQuestion_testcaseMissingExpectedOutput_throws() {
        QuestionForm form = validForm();
        form.getTestcases().add(testcase("入力だけ", "", false));
        assertInvalidWithMessage(form, "テストケースの期待出力を入力してください");
    }

    // 件数が足りないときも、期待出力の欠けた行を先に知らせる
    @Test
    void createQuestion_testcaseMissingExpectedOutput_checkedBeforeCounts() {
        QuestionForm form = validForm();
        form.getTestcases().clear();
        form.getTestcases().add(testcase("入力だけ", "", true));
        assertInvalidWithMessage(form, "テストケースの期待出力を入力してください");
    }

    @Test
    void createQuestion_testcaseBlankStdin_ok() {
        QuestionForm form = validForm();
        form.getTestcases().clear();
        form.getTestcases().add(testcase("", "出力", true));
        form.getTestcases().add(testcase("", "出力", true));
        form.getTestcases().add(testcase("", "出力", false));
        assertEquals(10, questionService.createQuestion(form, admin()));
        verify(testcaseRepository, times(3)).insertTestcase(any(Testcase.class));
    }

    @Test
    void createQuestion_noModelAnswers_throws() {
        QuestionForm form = validForm();
        form.getModelAnswers().clear();
        assertInvalid(form);
    }

    @Test
    void createQuestion_unknownLanguage_throws() {
        QuestionForm form = validForm();
        form.getModelAnswers().clear();
        form.getModelAnswers().add(modelAnswer(99, "code"));
        assertInvalidWithMessage(form, "模範解答の言語を選択してください");
    }

    @Test
    void 模範解答が2つ以上なら同じ言語でも違う言語でも入力エラー() {
        for (int languageId : new int[]{1, 2}) {
            QuestionForm form = validForm();
            form.getModelAnswers().add(modelAnswer(languageId, "another"));
            assertInvalidWithMessage(form, "模範解答は1つにしてください");
        }
    }

    // 画面のフォームは改行を CRLF で送る。試し実行と同じ LF で採点できるように直して保存する
    @Test
    void テストケースと模範解答の改行はLFで保存する() {
        QuestionForm form = validForm();
        form.getTestcases().set(0, testcase("1\r\n2\r\n", "3\r\n4", true));
        form.getModelAnswers().set(0, modelAnswer(1, "a\r\nb"));

        questionService.createQuestion(form, admin());

        ArgumentCaptor<Testcase> testcase = ArgumentCaptor.forClass(Testcase.class);
        verify(testcaseRepository, times(3)).insertTestcase(testcase.capture());
        assertEquals("1\n2\n", testcase.getAllValues().get(0).getStdin());
        assertEquals("3\n4", testcase.getAllValues().get(0).getExpectedOutput());
        ArgumentCaptor<ModelAnswer> modelAnswer = ArgumentCaptor.forClass(ModelAnswer.class);
        verify(modelAnswerRepository).insertModelAnswer(modelAnswer.capture());
        assertEquals("a\nb", modelAnswer.getValue().getAnswer());
    }

    @Test
    void createQuestion_blankRowsAreIgnored() {
        QuestionForm form = validForm();
        form.getSections().add(section("", " "));
        form.getTestcases().add(testcase("", "", true));
        form.getTestcases().add(testcase("2 3", "5", false));
        form.getModelAnswers().add(modelAnswer(2, ""));

        assertEquals(10, questionService.createQuestion(form, admin()));

        verify(sectionRepository, times(1)).insertSection(any());
        verify(modelAnswerRepository, times(1)).insertModelAnswer(any());
        ArgumentCaptor<Testcase> testcase = ArgumentCaptor.forClass(Testcase.class);
        verify(testcaseRepository, times(4)).insertTestcase(testcase.capture());
        assertEquals(1, testcase.getAllValues().get(0).getDisplayOrder());
        assertEquals(4, testcase.getAllValues().get(3).getDisplayOrder());
    }

    @Test
    void createQuestion_nullRowsAreIgnored() {
        QuestionForm form = validForm();
        form.getSections().add(null);
        form.getSections().add(section("名前2", "内容2"));
        form.getTestcases().add(null);
        form.getTestcases().add(testcase("2 3", "5", false));
        form.getModelAnswers().add(null);

        assertEquals(10, questionService.createQuestion(form, admin()));

        verify(sectionRepository, times(2)).insertSection(any());
        ArgumentCaptor<Testcase> testcase = ArgumentCaptor.forClass(Testcase.class);
        verify(testcaseRepository, times(4)).insertTestcase(testcase.capture());
        assertEquals(1, testcase.getAllValues().get(0).getDisplayOrder());
        assertEquals(4, testcase.getAllValues().get(3).getDisplayOrder());
        verify(modelAnswerRepository, times(1)).insertModelAnswer(any());
    }

    @Test
    void createQuestion_withImage_savesRowThenFile() {
        when(questionImageRepository.existsQuestionImageByName(anyString())).thenReturn(true, false);
        QuestionForm form = validForm();
        form.getImages().add(png("図.png"));

        questionService.createQuestion(form, admin());

        ArgumentCaptor<String> checked = ArgumentCaptor.forClass(String.class);
        verify(questionImageRepository, times(2)).existsQuestionImageByName(checked.capture());
        assertNotEquals(checked.getAllValues().get(0), checked.getAllValues().get(1));
        String second = checked.getAllValues().get(1);
        ArgumentCaptor<QuestionImage> image = ArgumentCaptor.forClass(QuestionImage.class);
        InOrder inOrder = inOrder(questionImageRepository, imageFileStorage);
        inOrder.verify(questionImageRepository).insertQuestionImage(image.capture());
        inOrder.verify(imageFileStorage).save(eq(image.getValue().getName() + ".png"), eq(PNG));
        assertEquals(second, image.getValue().getName());
        assertEquals("図.png", image.getValue().getTitle());
        assertEquals("image/png", image.getValue().getMimetype());
        assertEquals(10, image.getValue().getQuestionId());
    }

    @Test
    void createQuestion_emptyFileIsIgnored() {
        QuestionForm form = validForm();
        form.getImages().add(new MockMultipartFile("images", "", "application/octet-stream", new byte[0]));

        assertEquals(10, questionService.createQuestion(form, admin()));

        verify(questionImageRepository, never()).insertQuestionImage(any());
        verify(imageFileStorage, never()).save(anyString(), any());
    }

    @Test
    void createQuestion_elevenImages_throws() {
        QuestionForm form = validForm();
        for (int i = 0; i < 11; i++) {
            form.getImages().add(png("a" + i + ".png"));
        }
        assertInvalid(form);
    }

    @Test
    void createQuestion_tenImages_ok() {
        QuestionForm form = validForm();
        for (int i = 0; i < 10; i++) {
            form.getImages().add(png("a" + i + ".png"));
        }
        assertEquals(10, questionService.createQuestion(form, admin()));
        verify(imageFileStorage, times(10)).save(anyString(), any());
    }

    private MockMultipartFile pngOfSize(int size) {
        byte[] content = new byte[size];
        System.arraycopy(PNG, 0, content, 0, PNG.length);
        return new MockMultipartFile("images", "big.png", "image/png", content);
    }

    @Test
    void createQuestion_imageOver5MB_throws() {
        QuestionForm form = validForm();
        form.getImages().add(pngOfSize(5 * 1024 * 1024 + 1));
        assertInvalid(form);
    }

    @Test
    void createQuestion_image5MB_ok() {
        QuestionForm form = validForm();
        form.getImages().add(pngOfSize(5 * 1024 * 1024));
        assertEquals(10, questionService.createQuestion(form, admin()));
    }

    @Test
    void createQuestion_nonImageFile_throws() {
        QuestionForm form = validForm();
        form.getImages().add(new MockMultipartFile("images", "a.txt", "image/png", "text".getBytes()));
        assertInvalid(form);
    }

    @Test
    void createQuestion_imageTitleTooLong_throws() {
        QuestionForm form = validForm();
        form.getImages().add(png("a".repeat(252) + ".png"));
        assertInvalid(form);
    }

    @Test
    void createQuestion_writeFails_deletesWrittenFilesAndThrows() {
        QuestionForm form = validForm();
        form.getImages().add(png("1.png"));
        form.getImages().add(png("2.png"));
        UncheckedIOException failure = new UncheckedIOException(new java.io.IOException("disk full"));
        doNothing().doThrow(failure).when(imageFileStorage).save(anyString(), any());

        UncheckedIOException thrown = assertThrows(UncheckedIOException.class,
                () -> questionService.createQuestion(form, admin()));

        assertSame(failure, thrown);
        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        verify(imageFileStorage, times(2)).save(saved.capture(), any());
        verify(imageFileStorage, times(1)).delete(saved.getAllValues().get(0));
        verify(imageFileStorage, never()).delete(saved.getAllValues().get(1));
    }

    @Test
    void createQuestion_insertImageFailsAfterWrite_deletesWrittenFiles() {
        QuestionForm form = validForm();
        form.getImages().add(png("1.png"));
        form.getImages().add(png("2.png"));
        RuntimeException failure = new RuntimeException("insert failed");
        doNothing().doThrow(failure).when(questionImageRepository).insertQuestionImage(any());

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> questionService.createQuestion(form, admin()));

        assertSame(failure, thrown);
        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        verify(imageFileStorage, times(1)).save(saved.capture(), any());
        verify(imageFileStorage, times(1)).delete(saved.getValue());
    }

    @Test
    void getQuestionImage_returnsBytesAndMimetype() {
        String name = "123e4567-e89b-12d3-a456-426614174000";
        QuestionImage image = new QuestionImage();
        image.setMimetype("image/png");
        when(questionImageRepository.getQuestionImageByName(name)).thenReturn(image);
        when(imageFileStorage.load(name + ".png")).thenReturn(Optional.of(PNG));

        QuestionImageViewModel result = questionService.getQuestionImage(name);

        assertEquals("image/png", result.getMimetype());
        assertArrayEquals(PNG, result.getContent());
    }

    @Test
    void getQuestionImage_invalidUuid_throwsNotFound() {
        assertThrows(QuestionImageNotFoundException.class, () -> questionService.getQuestionImage("abc"));
        verifyNoInteractions(questionImageRepository);
    }

    @Test
    void getQuestionImage_nonCanonicalUuid_throwsNotFound() {
        assertThrows(QuestionImageNotFoundException.class, () -> questionService.getQuestionImage("1-1-1-1-1"));
        verifyNoInteractions(questionImageRepository);
    }

    @Test
    void getQuestionImage_uppercaseUuid_throwsNotFound() {
        assertThrows(QuestionImageNotFoundException.class,
                () -> questionService.getQuestionImage("123E4567-E89B-12D3-A456-426614174000"));
        verifyNoInteractions(questionImageRepository);
    }

    @Test
    void getQuestionImage_noRow_throwsNotFound() {
        String name = "123e4567-e89b-12d3-a456-426614174000";
        when(questionImageRepository.getQuestionImageByName(name)).thenReturn(null);
        assertThrows(QuestionImageNotFoundException.class, () -> questionService.getQuestionImage(name));
    }

    @Test
    void getQuestionImage_noFile_throwsNotFound() {
        String name = "123e4567-e89b-12d3-a456-426614174000";
        QuestionImage image = new QuestionImage();
        image.setMimetype("image/png");
        when(questionImageRepository.getQuestionImageByName(name)).thenReturn(image);
        when(imageFileStorage.load(name + ".png")).thenReturn(Optional.empty());
        assertThrows(QuestionImageNotFoundException.class, () -> questionService.getQuestionImage(name));
    }

    // 未削除の問題。作成者を指定する
    private Question question(boolean approved, int createdUserId) {
        Question question = new Question();
        question.setId(5);
        question.setApproved(approved);
        question.setDeleted(false);
        question.setCreatedUserId(createdUserId);
        return question;
    }

    @Test
    void 削除_問題がなければQuestionNotFoundException() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(null);
        QuestionNotFoundException e = assertThrows(QuestionNotFoundException.class,
                () -> questionService.deleteQuestion(5, admin()));
        assertEquals("問題が見つかりません", e.getMessage());
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
        verify(questionRepository, never()).deleteUnapprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_削除済みならQuestionNotFoundException() {
        Question question = question(true, 2);
        question.setDeleted(true);
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question);
        QuestionNotFoundException e = assertThrows(QuestionNotFoundException.class,
                () -> questionService.deleteQuestion(5, admin()));
        assertEquals("問題が見つかりません", e.getMessage());
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
        verify(questionRepository, never()).deleteUnapprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_大会運営は承認済みの問題を削除できない() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(true, 2));
        QuestionDeleteNotAllowedException e = assertThrows(QuestionDeleteNotAllowedException.class,
                () -> questionService.deleteQuestion(5, organizer()));
        assertEquals("この問題を削除する権限がありません", e.getMessage());
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
        verify(questionRepository, never()).deleteUnapprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_管理者は開催前の大会で出題する承認済みの問題を削除できない() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(true, 2));
        when(questionRepository.isQuestionInUpcomingTournament(5)).thenReturn(true);
        QuestionInUpcomingTournamentException e = assertThrows(QuestionInUpcomingTournamentException.class,
                () -> questionService.deleteQuestion(5, admin()));
        assertEquals("開催前または開催中の大会で出題する問題は削除できません", e.getMessage());
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_管理者はほかの人の承認済みの問題を削除できる() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(true, 2));
        when(questionRepository.isQuestionInUpcomingTournament(5)).thenReturn(false);
        when(questionRepository.deleteApprovedQuestion(5, 1)).thenReturn(1);
        assertDoesNotThrow(() -> questionService.deleteQuestion(5, admin()));
        verify(questionRepository).deleteApprovedQuestion(5, 1);
        verify(questionRepository, never()).deleteUnapprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_ほかの人の未承認の問題は管理者でも削除できない() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(false, 2));
        QuestionDeleteNotAllowedException e = assertThrows(QuestionDeleteNotAllowedException.class,
                () -> questionService.deleteQuestion(5, admin()));
        assertEquals("この問題を削除する権限がありません", e.getMessage());
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
        verify(questionRepository, never()).deleteUnapprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_承認待ちの問題は削除できない() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(false, 2));
        when(questionRepository.isQuestionAwaitingReview(5)).thenReturn(true);
        QuestionAwaitingReviewException e = assertThrows(QuestionAwaitingReviewException.class,
                () -> questionService.deleteQuestion(5, organizer()));
        assertEquals("承認待ちの問題は削除できません", e.getMessage());
        verify(questionRepository, never()).deleteUnapprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_大会運営は自分の未承認の問題を削除できる() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(false, 2));
        when(questionRepository.isQuestionAwaitingReview(5)).thenReturn(false);
        when(questionRepository.deleteUnapprovedQuestion(5, 2)).thenReturn(1);
        assertDoesNotThrow(() -> questionService.deleteQuestion(5, organizer()));
        verify(questionRepository).deleteUnapprovedQuestion(5, 2);
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_管理者は自分の未承認の問題を削除できる() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(false, 1));
        when(questionRepository.isQuestionAwaitingReview(5)).thenReturn(false);
        when(questionRepository.deleteUnapprovedQuestion(5, 1)).thenReturn(1);
        assertDoesNotThrow(() -> questionService.deleteQuestion(5, admin()));
        verify(questionRepository).deleteUnapprovedQuestion(5, 1);
        verify(questionRepository, never()).deleteApprovedQuestion(anyInt(), anyInt());
    }

    @Test
    void 削除_承認済みの更新が0件なら確認をやり直して当てはまる例外を投げる() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(true, 2));
        when(questionRepository.isQuestionInUpcomingTournament(5)).thenReturn(false, true);
        when(questionRepository.deleteApprovedQuestion(5, 1)).thenReturn(0);
        assertThrows(QuestionInUpcomingTournamentException.class,
                () -> questionService.deleteQuestion(5, admin()));
    }

    @Test
    void 削除_未承認の更新が0件なら確認をやり直して当てはまる例外を投げる() {
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question(false, 2));
        when(questionRepository.isQuestionAwaitingReview(5)).thenReturn(false, true);
        when(questionRepository.deleteUnapprovedQuestion(5, 2)).thenReturn(0);
        assertThrows(QuestionAwaitingReviewException.class,
                () -> questionService.deleteQuestion(5, organizer()));
    }

    // ---- 編集 ----

    // 編集の対象（id 5）を用意する。画面用と更新用（FOR UPDATE）の両方で同じ行を返す
    private void givenQuestion(Question question) {
        when(questionRepository.getQuestionById(5)).thenReturn(question);
        when(questionRepository.getQuestionByIdForUpdate(5)).thenReturn(question);
    }

    private void assertEditNotAllowed(Question question, LoginUserDetails loginUser, String message) {
        givenQuestion(question);
        QuestionEditNotAllowedException e = assertThrows(QuestionEditNotAllowedException.class,
                () -> questionService.getQuestionForm(5, loginUser));
        assertEquals(message, e.getMessage());
        e = assertThrows(QuestionEditNotAllowedException.class,
                () -> questionService.updateQuestion(5, validForm(), loginUser));
        assertEquals(message, e.getMessage());
        verify(questionRepository, never()).updateQuestion(any(), anyBoolean());
        verify(testcaseRepository, never()).deleteTestcasesByQuestionId(anyInt());
    }

    @Test
    void 編集_大会運営は承認済みの問題を編集できない() {
        assertEditNotAllowed(question(true, 2), organizer(), "この問題を編集する権限がありません");
    }

    @Test
    void 編集_大会運営は他人の未承認の問題を編集できない() {
        assertEditNotAllowed(question(false, 3), organizer(), "この問題を編集する権限がありません");
    }

    @Test
    void 編集_管理者でも他人の未承認の問題は編集できない() {
        assertEditNotAllowed(question(false, 2), admin(), "この問題を編集する権限がありません");
    }

    @Test
    void 編集_開催中か終了した大会で出題した問題は編集できない() {
        when(questionRepository.isQuestionInStartedTournament(5)).thenReturn(true);
        assertEditNotAllowed(question(true, 2), admin(), "開催中または終了した大会で出題した問題は編集できません");
    }

    @Test
    void 編集_作成者でも開催中か終了した大会で出題した問題は編集できない() {
        when(questionRepository.isQuestionInStartedTournament(5)).thenReturn(true);
        assertEditNotAllowed(question(false, 2), organizer(), "開催中または終了した大会で出題した問題は編集できません");
    }

    @Test
    void 編集_問題がないか削除済みならQuestionNotFoundException() {
        givenQuestion(null);
        assertThrows(QuestionNotFoundException.class, () -> questionService.getQuestionForm(5, admin()));
        assertThrows(QuestionNotFoundException.class, () -> questionService.updateQuestion(5, validForm(), admin()));

        Question deleted = question(false, 1);
        deleted.setDeleted(true);
        givenQuestion(deleted);
        QuestionNotFoundException e = assertThrows(QuestionNotFoundException.class,
                () -> questionService.getQuestionForm(5, admin()));
        assertEquals("問題が見つかりません", e.getMessage());
        verify(questionRepository, never()).updateQuestion(any(), anyBoolean());
    }

    @Test
    void 編集_画面には今の値を入れたフォームを返す() {
        Question question = question(true, 2);
        question.setName("問題5");
        question.setManagementName("2027年夏作成");
        question.setDifficulty(1);
        question.setNotes("備考");
        question.setStatement("問題文");
        question.setExplanationInput("入力の説明");
        question.setExplanationOutput("出力の説明");
        givenQuestion(question);
        Section section = new Section();
        section.setName("ヒント");
        section.setContent("内容");
        when(sectionRepository.getSectionsByQuestionId(5)).thenReturn(List.of(section));
        Testcase sample = new Testcase();
        sample.setStdin(null);
        sample.setExpectedOutput("3");
        sample.setSample(true);
        Testcase grading = new Testcase();
        grading.setStdin("4 5");
        grading.setExpectedOutput("9");
        when(testcaseRepository.getTestcasesByQuestionId(5)).thenReturn(List.of(sample, grading));
        ModelAnswer modelAnswer = new ModelAnswer();
        modelAnswer.setLanguageId(2);
        modelAnswer.setAnswer("code");
        when(modelAnswerRepository.getModelAnswersByQuestionId(5)).thenReturn(List.of(modelAnswer));

        QuestionForm form = questionService.getQuestionForm(5, admin());

        assertEquals("問題5", form.getName());
        assertEquals("2027年夏作成", form.getManagementName());
        assertEquals(1, form.getDifficulty());
        assertEquals("備考", form.getNotes());
        assertEquals("問題文", form.getStatement());
        assertEquals("入力の説明", form.getExplanationInput());
        assertEquals("出力の説明", form.getExplanationOutput());
        assertEquals(1, form.getSections().size());
        assertEquals("ヒント", form.getSections().get(0).getName());
        assertEquals("内容", form.getSections().get(0).getContent());
        assertEquals(2, form.getTestcases().size());
        assertNull(form.getTestcases().get(0).getStdin());
        assertEquals("3", form.getTestcases().get(0).getExpectedOutput());
        assertTrue(form.getTestcases().get(0).isSample());
        assertEquals("4 5", form.getTestcases().get(1).getStdin());
        assertFalse(form.getTestcases().get(1).isSample());
        assertEquals(1, form.getModelAnswers().size());
        assertEquals(2, form.getModelAnswers().get(0).getLanguageId());
        assertEquals("code", form.getModelAnswers().get(0).getAnswer());
        assertTrue(form.getImages().isEmpty());
    }

    @Test
    void 編集_作成者は自分の未承認の問題の画面を開ける() {
        givenQuestion(question(false, 2));
        assertNotNull(questionService.getQuestionForm(5, organizer()));
    }

    @Test
    void 編集_管理者は承認済みの問題を更新し子の行を入れ直す() {
        givenQuestion(question(true, 3));
        when(questionRepository.updateQuestion(any(), eq(true))).thenReturn(1);
        QuestionForm form = validForm();
        form.getTestcases().get(0).setStdin("  ");

        questionService.updateQuestion(5, form, admin());

        ArgumentCaptor<Question> captor = ArgumentCaptor.forClass(Question.class);
        InOrder inOrder = inOrder(questionRepository, sectionRepository, testcaseRepository, modelAnswerRepository);
        inOrder.verify(questionRepository).getQuestionByIdForUpdate(5);
        inOrder.verify(questionRepository).updateQuestion(captor.capture(), eq(true));
        inOrder.verify(sectionRepository).deleteSectionsByQuestionId(5);
        inOrder.verify(testcaseRepository).deleteTestcasesByQuestionId(5);
        inOrder.verify(modelAnswerRepository).deleteModelAnswersByQuestionId(5);
        inOrder.verify(sectionRepository).insertSection(any());
        inOrder.verify(testcaseRepository, times(3)).insertTestcase(any());
        inOrder.verify(modelAnswerRepository).insertModelAnswer(any());
        Question updated = captor.getValue();
        assertEquals(5, updated.getId());
        assertEquals("問題1", updated.getName());
        assertEquals(1, updated.getDifficulty());
        assertEquals("備考", updated.getNotes());
        assertEquals("問題文", updated.getStatement());
        assertEquals("入力の説明", updated.getExplanationInput());
        assertEquals("出力の説明", updated.getExplanationOutput());
        assertEquals(1, updated.getUpdatedUserId());

        ArgumentCaptor<Testcase> testcases = ArgumentCaptor.forClass(Testcase.class);
        verify(testcaseRepository, times(3)).insertTestcase(testcases.capture());
        assertEquals(5, testcases.getAllValues().get(0).getQuestionId());
        assertNull(testcases.getAllValues().get(0).getStdin());
        assertEquals(List.of(1, 2, 3), testcases.getAllValues().stream().map(Testcase::getDisplayOrder).toList());
        ArgumentCaptor<Section> sections = ArgumentCaptor.forClass(Section.class);
        verify(sectionRepository).insertSection(sections.capture());
        assertEquals(5, sections.getValue().getQuestionId());
        ArgumentCaptor<ModelAnswer> modelAnswers = ArgumentCaptor.forClass(ModelAnswer.class);
        verify(modelAnswerRepository).insertModelAnswer(modelAnswers.capture());
        assertEquals(5, modelAnswers.getValue().getQuestionId());
        assertEquals(1, modelAnswers.getValue().getCreatedUserId());
        verify(questionRepository, never()).insertQuestion(any());
    }

    @Test
    void 編集_作成者は自分の未承認の問題を更新できる() {
        givenQuestion(question(false, 2));
        when(questionRepository.updateQuestion(any(), eq(false))).thenReturn(1);

        questionService.updateQuestion(5, validForm(), organizer());

        verify(questionRepository).updateQuestion(any(), eq(false));
        verify(testcaseRepository, times(3)).insertTestcase(any());
    }

    @Test
    void 編集_名前を変えなければ重複にならず自分以外と同じ名前なら入力エラー() {
        givenQuestion(question(true, 3));
        when(questionRepository.updateQuestion(any(), anyBoolean())).thenReturn(1);
        when(questionRepository.existsQuestionByName(anyString())).thenReturn(true);
        when(questionRepository.existsOtherQuestionByName("問題1", 5)).thenReturn(false);

        questionService.updateQuestion(5, validForm(), admin());
        verify(questionRepository).updateQuestion(any(), eq(true));

        when(questionRepository.existsOtherQuestionByName("問題1", 5)).thenReturn(true);
        InvalidQuestionEditInputException e = assertThrows(InvalidQuestionEditInputException.class,
                () -> questionService.updateQuestion(5, validForm(), admin()));
        assertEquals("この問題名はすでに使われています", e.getMessage());
        assertEquals(5, e.getQuestionId());
    }

    @Test
    void 編集_入力エラーは問題のidを持つ例外にして何も更新しない() {
        givenQuestion(question(true, 3));
        QuestionForm form = validForm();
        form.setStatement(" ");

        InvalidQuestionEditInputException e = assertThrows(InvalidQuestionEditInputException.class,
                () -> questionService.updateQuestion(5, form, admin()));

        assertEquals("問題文を入力してください", e.getMessage());
        assertEquals(5, e.getQuestionId());
        verify(questionRepository, never()).updateQuestion(any(), anyBoolean());
        verify(testcaseRepository, never()).deleteTestcasesByQuestionId(anyInt());
    }

    @Test
    void 編集_権限がなければ入力エラーより先に権限のエラーにする() {
        givenQuestion(question(false, 3));
        QuestionForm form = validForm();
        form.setName("");
        assertThrows(QuestionEditNotAllowedException.class, () -> questionService.updateQuestion(5, form, organizer()));
    }

    @Test
    void 編集_画像は今ある枚数と合わせて10枚まで() {
        givenQuestion(question(true, 3));
        when(questionImageRepository.countQuestionImagesByQuestionId(5)).thenReturn(9);
        QuestionForm form = validForm();
        form.getImages().add(png("a.png"));
        form.getImages().add(png("b.png"));

        InvalidQuestionEditInputException e = assertThrows(InvalidQuestionEditInputException.class,
                () -> questionService.updateQuestion(5, form, admin()));
        assertEquals("画像は10枚まで登録できます", e.getMessage());
        verify(questionRepository, never()).updateQuestion(any(), anyBoolean());
    }

    @Test
    void 編集_足した画像は今の問題に保存する() {
        givenQuestion(question(true, 3));
        when(questionRepository.updateQuestion(any(), anyBoolean())).thenReturn(1);
        when(questionImageRepository.countQuestionImagesByQuestionId(5)).thenReturn(9);
        QuestionForm form = validForm();
        form.getImages().add(png("a.png"));

        questionService.updateQuestion(5, form, admin());

        ArgumentCaptor<QuestionImage> captor = ArgumentCaptor.forClass(QuestionImage.class);
        verify(questionImageRepository).insertQuestionImage(captor.capture());
        assertEquals(5, captor.getValue().getQuestionId());
        assertEquals("a.png", captor.getValue().getTitle());
        verify(imageFileStorage).save(anyString(), any(byte[].class));
    }

    @Test
    void 編集_更新が0件なら確かめ直して当てはまる例外を投げる() {
        givenQuestion(question(true, 3));
        when(questionRepository.updateQuestion(any(), anyBoolean())).thenReturn(0);
        // 確認のあとで大会が始まった
        when(questionRepository.isQuestionInStartedTournament(5)).thenReturn(false, true);

        QuestionEditNotAllowedException e = assertThrows(QuestionEditNotAllowedException.class,
                () -> questionService.updateQuestion(5, validForm(), admin()));
        assertEquals("開催中または終了した大会で出題した問題は編集できません", e.getMessage());
        verify(testcaseRepository, never()).deleteTestcasesByQuestionId(anyInt());
    }

    // 問題詳細を開く問題を用意する。organizer() と admin() の id は 2
    private Question questionForDetail(int createdUserId, boolean approved) {
        Question question = new Question();
        question.setId(3);
        question.setName("問題3");
        question.setDifficulty(1);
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

        QuestionDetailViewModel detail = questionService.getQuestionDetail(3, organizer());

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
                questionService.getQuestionDetail(3, organizer()).getRequestHistory().get(0);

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
                questionService.getQuestionDetail(3, admin()).getRequestHistory().get(0);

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

        List<String> labels = questionService.getQuestionDetail(3, admin()).getRequestHistory().stream()
                .map(QuestionRequestHistoryViewModel::getStatusLabel).toList();

        assertEquals(List.of("確認待ち", "保留", "承認", "拒否"), labels);
    }

    @Test
    void 承認済みの問題はほかの大会運営も見られてリクエストがなければ履歴は空() {
        questionForDetail(9, true);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of());

        assertTrue(questionService.getQuestionDetail(3, organizer()).getRequestHistory().isEmpty());
    }

    @Test
    void 承認済みでないほかの人の問題は大会運営には見せない() {
        questionForDetail(9, false);

        QuestionViewNotAllowedException e = assertThrows(QuestionViewNotAllowedException.class,
                () -> questionService.getQuestionDetail(3, organizer()));

        assertEquals("この問題を見る権限がありません", e.getMessage());
        verifyNoInteractions(requestRepository);
    }

    @Test
    void ないか削除済みの問題の詳細は見つからない() {
        assertThrows(QuestionNotFoundException.class, () -> questionService.getQuestionDetail(99, admin()));

        questionForDetail(2, true).setDeleted(true);
        assertThrows(QuestionNotFoundException.class, () -> questionService.getQuestionDetail(3, admin()));
        verifyNoInteractions(requestRepository);
    }

    @Test
    void 問題詳細に問題の内容を渡す() {
        Question question = questionForDetail(2, false);
        question.setStatement("問題文");
        question.setExplanationInput("入力の説明");
        question.setExplanationOutput("出力の説明");
        question.setNotes("備考");
        Difficulty difficulty = new Difficulty();
        difficulty.setName("中級");
        difficulty.setEstimatedDuration(30);
        when(difficultyRepository.getDifficultyById(1)).thenReturn(difficulty);
        Section section = new Section();
        section.setName("ヒント");
        section.setContent("ヒントの内容");
        when(sectionRepository.getSectionsByQuestionId(3)).thenReturn(List.of(section));
        QuestionImage image = new QuestionImage();
        image.setName("uuid-1");
        image.setTitle("figure.png");
        when(questionImageRepository.getQuestionImagesByQuestionId(3)).thenReturn(List.of(image));
        Testcase sample = new Testcase();
        sample.setStdin("1\n2");
        sample.setExpectedOutput("3");
        sample.setSample(true);
        Testcase hidden = new Testcase();
        hidden.setExpectedOutput("0");
        when(testcaseRepository.getTestcasesByQuestionId(3)).thenReturn(List.of(sample, hidden));
        Language java = new Language();
        java.setName("Java");
        when(languageRepository.getLanguageById(1)).thenReturn(java);
        ModelAnswer modelAnswer = new ModelAnswer();
        modelAnswer.setLanguageId(1);
        modelAnswer.setAnswer("class Main {}");
        when(modelAnswerRepository.getModelAnswersByQuestionId(3)).thenReturn(List.of(modelAnswer));

        QuestionDetailViewModel detail = questionService.getQuestionDetail(3, organizer());

        assertEquals("中級", detail.getDifficultyName());
        assertEquals(30, detail.getEstimatedDuration());
        assertEquals("問題文", detail.getStatement());
        assertEquals("入力の説明", detail.getExplanationInput());
        assertEquals("出力の説明", detail.getExplanationOutput());
        assertEquals("備考", detail.getNotes());
        assertEquals("ヒント", detail.getSections().get(0).getName());
        assertEquals("ヒントの内容", detail.getSections().get(0).getContent());
        assertEquals("uuid-1", detail.getImages().get(0).getName());
        assertEquals("figure.png", detail.getImages().get(0).getTitle());
        assertEquals("1\n2", detail.getTestcases().get(0).getStdin());
        assertEquals("3", detail.getTestcases().get(0).getExpectedOutput());
        assertTrue(detail.getTestcases().get(0).isSample());
        assertNull(detail.getTestcases().get(1).getStdin());
        assertFalse(detail.getTestcases().get(1).isSample());
        assertEquals(1, detail.getModelAnswers().get(0).getLanguageId());
        assertEquals("Java", detail.getModelAnswers().get(0).getLanguageName());
        assertEquals("class Main {}", detail.getModelAnswers().get(0).getAnswer());
    }

    // organizer() が作った問題の、最新のリクエストに応じた状態
    private String statusOf(String questionStatus, boolean sent, LoginUserDetails loginUser) {
        questionForDetail(2, false);
        when(requestRepository.getRequestHistory(3)).thenReturn(
                List.of(history(questionStatus, null, sent), history("not_approved", "前回の理由", true)));
        return questionService.getQuestionDetail(3, loginUser).getStatusLabel();
    }

    @Test
    void 問題の状態は最新のリクエストで決まる() {
        assertEquals("未承認（判定待ち）", statusOf("not_reviewed", false, organizer()));
        assertEquals("未承認（拒否）", statusOf("not_approved", true, organizer()));
        assertEquals("未承認（保留）", statusOf("pending", true, organizer()));
        assertEquals("未承認（保留）", statusOf("pending", false, admin()));
    }

    @Test
    void 送信前の判断は問題の状態からも大会運営に分からない() {
        for (String status : List.of("approved", "not_approved", "pending")) {
            assertEquals("未承認（判定待ち）", statusOf(status, false, organizer()));
            QuestionDetailViewModel detail = questionService.getQuestionDetail(3, organizer());
            assertEquals("管理者の確認を待っている問題です。", detail.getStatusDescription());
            assertNull(detail.getReviewRequestId());
            assertNull(detail.getReviewDecisionLabel());
            assertNull(detail.getReviewReason());
        }
    }

    @Test
    void 承認済みと下書きの状態を渡す() {
        questionForDetail(2, true);
        assertEquals("承認済み", questionService.getQuestionDetail(3, organizer()).getStatusLabel());

        questionForDetail(2, false).setDraft(true);
        assertEquals("下書き", questionService.getQuestionDetail(3, organizer()).getStatusLabel());
    }

    @Test
    void 未送信のリクエストがあれば管理者に判定する先と保存済みの判断を渡す() {
        questionForDetail(2, false);
        QuestionRequestHistoryDto unsent = history("not_approved", "直してください", false);
        unsent.setRequestId(7);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(unsent));

        QuestionDetailViewModel detail = questionService.getQuestionDetail(3, admin());

        assertEquals(7, detail.getReviewRequestId());
        assertEquals("拒否", detail.getReviewDecisionLabel());
        assertEquals("直してください", detail.getReviewReason());

        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(history("not_reviewed", null, false)));
        assertNull(questionService.getQuestionDetail(3, admin()).getReviewDecisionLabel());
    }

    @Test
    void 結果を送信済みかリクエストがなければ管理者も判定できない() {
        questionForDetail(2, false);
        when(requestRepository.getRequestHistory(3)).thenReturn(List.of(history("not_approved", "直してください", true)));
        assertNull(questionService.getQuestionDetail(3, admin()).getReviewRequestId());

        when(requestRepository.getRequestHistory(3)).thenReturn(List.of());
        assertNull(questionService.getQuestionDetail(3, admin()).getReviewRequestId());
    }
}
