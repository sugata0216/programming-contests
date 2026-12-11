package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.entity.ModelAnswer;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.QuestionImage;
import com.example.programmingcontests.entity.Section;
import com.example.programmingcontests.entity.Testcase;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidQuestionInputException;
import com.example.programmingcontests.exception.QuestionAwaitingReviewException;
import com.example.programmingcontests.exception.QuestionDeleteNotAllowedException;
import com.example.programmingcontests.exception.QuestionImageNotFoundException;
import com.example.programmingcontests.exception.QuestionInUpcomingTournamentException;
import com.example.programmingcontests.exception.QuestionNotFoundException;
import com.example.programmingcontests.form.ModelAnswerForm;
import com.example.programmingcontests.form.QuestionForm;
import com.example.programmingcontests.form.SectionForm;
import com.example.programmingcontests.form.TestcaseForm;
import com.example.programmingcontests.repository.DifficultyRepository;
import com.example.programmingcontests.repository.LanguageRepository;
import com.example.programmingcontests.repository.ModelAnswerRepository;
import com.example.programmingcontests.repository.QuestionImageRepository;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.SectionRepository;
import com.example.programmingcontests.repository.TestcaseRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.util.ImageFileStorage;
import com.example.programmingcontests.util.ImageType;
import com.example.programmingcontests.viewmodel.QuestionImageViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.mock.web.MockMultipartFile;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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
        imageFileStorage = mock(ImageFileStorage.class);
        questionService = new QuestionService(questionRepository, sectionRepository, testcaseRepository,
                modelAnswerRepository, questionImageRepository, difficultyRepository, languageRepository,
                imageFileStorage);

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

    @Test
    void 承認済みは作成者で絞り込まずリポジトリの結果をそのまま返す() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getApprovedQuestions()).thenReturn(questions);

        assertSame(questions, questionService.getApprovedQuestions());
    }

    @Test
    void 管理者の仮保存は全員分() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getDraftQuestions()).thenReturn(questions);

        assertSame(questions, questionService.getDraftQuestions(admin()));
        verify(questionRepository, never()).getDraftQuestionsByCreatedUserId(anyInt());
    }

    @Test
    void 大会運営の仮保存は自分の分だけ() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getDraftQuestionsByCreatedUserId(2)).thenReturn(questions);

        assertSame(questions, questionService.getDraftQuestions(organizer()));
        verify(questionRepository, never()).getDraftQuestions();
    }

    @Test
    void 管理者のリクエスト済みは全員分() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getRequestedQuestions()).thenReturn(questions);

        assertSame(questions, questionService.getRequestedQuestions(admin()));
        verify(questionRepository, never()).getRequestedQuestionsByCreatedUserId(anyInt());
    }

    @Test
    void 大会運営のリクエスト済みは自分の分だけ() {
        List<Question> questions = List.of(new Question());
        when(questionRepository.getRequestedQuestionsByCreatedUserId(2)).thenReturn(questions);

        assertSame(questions, questionService.getRequestedQuestions(organizer()));
        verify(questionRepository, never()).getRequestedQuestions();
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
        form.getModelAnswers().add(modelAnswer(99, "code"));
        assertInvalid(form);
    }

    @Test
    void createQuestion_duplicateLanguage_throws() {
        QuestionForm form = validForm();
        form.getModelAnswers().add(modelAnswer(1, "another"));
        assertInvalid(form);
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
        form.getModelAnswers().add(modelAnswer(2, "code"));

        assertEquals(10, questionService.createQuestion(form, admin()));

        verify(sectionRepository, times(2)).insertSection(any());
        ArgumentCaptor<Testcase> testcase = ArgumentCaptor.forClass(Testcase.class);
        verify(testcaseRepository, times(4)).insertTestcase(testcase.capture());
        assertEquals(1, testcase.getAllValues().get(0).getDisplayOrder());
        assertEquals(4, testcase.getAllValues().get(3).getDisplayOrder());
        verify(modelAnswerRepository, times(2)).insertModelAnswer(any());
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
}
