package com.example.programmingcontests.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class QuestionService {
    private static final int NAME_MAX_LENGTH = 255;
    private static final int TEXT_MAX_LENGTH = 49_999;
    private static final int IMAGE_MAX_COUNT = 10;
    private static final int IMAGE_MAX_BYTES = 5 * 1024 * 1024;

    private final QuestionRepository questionRepository;
    private final SectionRepository sectionRepository;
    private final TestcaseRepository testcaseRepository;
    private final ModelAnswerRepository modelAnswerRepository;
    private final QuestionImageRepository questionImageRepository;
    private final DifficultyRepository difficultyRepository;
    private final LanguageRepository languageRepository;
    private final ImageFileStorage imageFileStorage;

    public QuestionService(QuestionRepository questionRepository,
                           SectionRepository sectionRepository,
                           TestcaseRepository testcaseRepository,
                           ModelAnswerRepository modelAnswerRepository,
                           QuestionImageRepository questionImageRepository,
                           DifficultyRepository difficultyRepository,
                           LanguageRepository languageRepository,
                           ImageFileStorage imageFileStorage) {
        this.questionRepository = questionRepository;
        this.sectionRepository = sectionRepository;
        this.testcaseRepository = testcaseRepository;
        this.modelAnswerRepository = modelAnswerRepository;
        this.questionImageRepository = questionImageRepository;
        this.difficultyRepository = difficultyRepository;
        this.languageRepository = languageRepository;
        this.imageFileStorage = imageFileStorage;
    }

    // 承認済みの問題は、大会運営も管理者もすべて見られる
    public List<Question> getApprovedQuestions() {
        return questionRepository.getApprovedQuestions();
    }

    // 仮保存の問題は、管理者はすべて、それ以外（大会運営）は自分が作った問題だけ見られる
    public List<Question> getDraftQuestions(LoginUserDetails loginUser) {
        if (loginUser.getRole().equals("ADMIN")) {
            return questionRepository.getDraftQuestions();
        }
        return questionRepository.getDraftQuestionsByCreatedUserId(loginUser.getId());
    }

    // リクエスト済みの問題は、管理者はすべて、それ以外（大会運営）は自分が作った問題だけ見られる
    public List<Question> getRequestedQuestions(LoginUserDetails loginUser) {
        if (loginUser.getRole().equals("ADMIN")) {
            return questionRepository.getRequestedQuestions();
        }
        return questionRepository.getRequestedQuestionsByCreatedUserId(loginUser.getId());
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
        boolean allowed = question.isApproved()
                ? isAdmin(loginUser)
                : question.getCreatedUserId() == loginUser.getId();
        if (!allowed) {
            throw new QuestionEditNotAllowedException("この問題を編集する権限がありません");
        }
        if (questionRepository.isQuestionInStartedTournament(question.getId())) {
            throw new QuestionEditNotAllowedException("開催中または終了した大会で出題した問題は編集できません");
        }
    }

    private boolean isAdmin(LoginUserDetails loginUser) {
        return loginUser.getRole().equals("ADMIN");
    }

    private Question toQuestion(QuestionForm form) {
        Question question = new Question();
        question.setName(form.getName());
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
            testcase.setStdin(isBlank(testcaseForm.getStdin()) ? null : testcaseForm.getStdin());
            testcase.setExpectedOutput(testcaseForm.getExpectedOutput());
            testcase.setSample(testcaseForm.isSample());
            testcase.setDisplayOrder(order++);
            testcaseRepository.insertTestcase(testcase);
        }

        for (ModelAnswerForm modelAnswerForm : modelAnswers) {
            ModelAnswer modelAnswer = new ModelAnswer();
            modelAnswer.setQuestionId(questionId);
            modelAnswer.setLanguageId(modelAnswerForm.getLanguageId());
            modelAnswer.setAnswer(modelAnswerForm.getAnswer());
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
            throw new InvalidQuestionInputException("模範解答を1つ以上入力してください");
        }
        Set<Integer> languageIds = new HashSet<>();
        for (ModelAnswerForm modelAnswer : modelAnswers) {
            Integer languageId = modelAnswer.getLanguageId();
            if (languageId == null || languageRepository.getLanguageById(languageId) == null) {
                throw new InvalidQuestionInputException("模範解答の言語を選択してください");
            }
            if (!languageIds.add(languageId)) {
                throw new InvalidQuestionInputException("同じ言語の模範解答が複数あります。言語ごとに1つにしてください");
            }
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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // PostgreSQL の char_length に合わせ、コードポイントで数える
    private int length(String value) {
        return value.codePointCount(0, value.length());
    }
}
