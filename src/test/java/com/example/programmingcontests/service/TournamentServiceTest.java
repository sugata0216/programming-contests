package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.TournamentQuestionDto;
import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.exception.TournamentNotEditableException;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentNotPublishableException;
import com.example.programmingcontests.exception.TournamentNotStartableException;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.DifficultyRepository;
import com.example.programmingcontests.repository.EntryUserRepository;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.TournamentNoticeTokenRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.util.TournamentNoticeMailSender;
import com.example.programmingcontests.util.UrlTokenGenerator;
import com.example.programmingcontests.viewmodel.AdminTournamentDetailViewModel;
import com.example.programmingcontests.viewmodel.QuestionViewModel;
import com.example.programmingcontests.viewmodel.TournamentViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.dao.DuplicateKeyException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TournamentServiceTest {
    private static final String DUPLICATE_MESSAGE =
            "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります";
    private static final String URL_MESSAGE = "URLは英数字・ハイフン・アンダースコアの36文字以内で入力してください";

    private static final String CANNOT_USE_MESSAGE = "出題できない問題が選ばれています";

    private TournamentRepository tournamentRepository;
    private QuestionRepository questionRepository;
    private DifficultyRepository difficultyRepository;
    private UserRepository userRepository;
    private EntryUserRepository entryUserRepository;
    private TournamentNoticeTokenRepository tournamentNoticeTokenRepository;
    private UrlTokenGenerator urlTokenGenerator;
    private TournamentNoticeMailSender tournamentNoticeMailSender;
    private TournamentService tournamentService;

    @BeforeEach
    void setUp() {
        tournamentRepository = mock(TournamentRepository.class);
        questionRepository = mock(QuestionRepository.class);
        difficultyRepository = mock(DifficultyRepository.class);
        userRepository = mock(UserRepository.class);
        entryUserRepository = mock(EntryUserRepository.class);
        tournamentNoticeTokenRepository = mock(TournamentNoticeTokenRepository.class);
        urlTokenGenerator = mock(UrlTokenGenerator.class);
        tournamentNoticeMailSender = mock(TournamentNoticeMailSender.class);
        tournamentService = new TournamentService(tournamentRepository, questionRepository, difficultyRepository,
                userRepository, entryUserRepository, tournamentNoticeTokenRepository, urlTokenGenerator, tournamentNoticeMailSender,
                "https://contests.example.com");
        when(questionRepository.getApprovedQuestions()).thenReturn(List.of(
                question(3, "二分探索", 1), question(5, "最短経路", 2)));
        when(difficultyRepository.getAllDifficulties()).thenReturn(List.of(
                difficulty(1, "やさしい"), difficulty(2, "ふつう")));
        doAnswer(invocation -> {
            invocation.<Tournament>getArgument(0).setId(10);
            return null;
        }).when(tournamentRepository).insertTournament(any());
    }

    private Question question(int id, String name, int difficulty) {
        Question question = new Question();
        question.setId(id);
        question.setName(name);
        question.setDifficulty(difficulty);
        return question;
    }

    private Difficulty difficulty(int id, String name) {
        Difficulty difficulty = new Difficulty();
        difficulty.setId(id);
        difficulty.setName(name);
        return difficulty;
    }

    private TournamentForm formWithQuestions(String... questionIds) {
        TournamentForm form = validForm();
        form.setQuestionIds(List.of(questionIds));
        return form;
    }

    private QuestionViewModel option(int id, String label) {
        QuestionViewModel option = new QuestionViewModel();
        option.setId(id);
        option.setLabel(label);
        return option;
    }

    private TournamentForm validForm() {
        TournamentForm form = new TournamentForm();
        form.setName("春の大会");
        form.setDate("2099-04-01T10:00");
        form.setTimeLimit("120");
        form.setDescription("概要");
        form.setUrl(null);
        form.setStopRemainingTime(null);
        return form;
    }

    private Tournament saved() {
        ArgumentCaptor<Tournament> captor = ArgumentCaptor.forClass(Tournament.class);
        verify(tournamentRepository).insertTournament(captor.capture());
        return captor.getValue();
    }

    private void assertInvalid(TournamentForm form, String message) {
        InvalidTournamentInputException e = assertThrows(InvalidTournamentInputException.class,
                () -> tournamentService.createTournament(form));
        assertEquals(message, e.getMessage());
        verify(tournamentRepository, never()).insertTournament(any());
        verify(tournamentRepository, never()).insertQuestionList(anyInt(), anyInt(), anyInt());
    }

    @Test
    void 大会のURLの前半はアプリのURLから作る() {
        assertEquals("https://contests.example.com/programmingContests/", tournamentService.getEntryUrlPrefix());
    }

    @Test
    void 正しい入力なら下書きとして登録する() {
        tournamentService.createTournament(validForm());

        Tournament t = saved();
        assertEquals("春の大会", t.getName());
        assertEquals("概要", t.getDescription());
        assertEquals(120, t.getTimeLimit());
        assertEquals(OffsetDateTime.of(2099, 4, 1, 10, 0, 0, 0, ZoneOffset.ofHours(9)), t.getDate());
    }

    @Test
    void URLが空ならUUIDを振る() {
        for (String url : new String[]{null, "   "}) {
            TournamentRepository repo = mock(TournamentRepository.class);
            TournamentService service = new TournamentService(repo, questionRepository, difficultyRepository,
                    userRepository, entryUserRepository, tournamentNoticeTokenRepository, urlTokenGenerator, tournamentNoticeMailSender,
                "https://contests.example.com");
            TournamentForm form = validForm();
            form.setUrl(url);

            service.createTournament(form);

            ArgumentCaptor<Tournament> captor = ArgumentCaptor.forClass(Tournament.class);
            verify(repo).insertTournament(captor.capture());
            String saved = captor.getValue().getUrl();
            assertEquals(36, saved.length());
            assertEquals(saved, UUID.fromString(saved).toString());
            verify(repo).existsTournamentByUrl(saved);
        }
    }

    @Test
    void 振ったUUIDが使われていれば振り直す() {
        TournamentForm form = validForm();
        form.setUrl(null);
        when(tournamentRepository.existsTournamentByUrl(anyString())).thenReturn(true, false);

        tournamentService.createTournament(form);

        ArgumentCaptor<String> checked = ArgumentCaptor.forClass(String.class);
        verify(tournamentRepository, times(2)).existsTournamentByUrl(checked.capture());
        assertNotEquals(checked.getAllValues().get(0), checked.getAllValues().get(1));
        assertEquals(checked.getAllValues().get(1), saved().getUrl());
    }

    @Test
    void URLを入力するとその値で登録する() {
        TournamentForm form = validForm();
        form.setUrl("spring-2099");
        when(tournamentRepository.existsTournamentByUrl("spring-2099")).thenReturn(false);

        tournamentService.createTournament(form);

        assertEquals("spring-2099", saved().getUrl());
    }

    @Test
    void 更新停止を入力するとその値で登録する() {
        TournamentForm form = validForm();
        form.setStopRemainingTime("30");
        tournamentService.createTournament(form);
        assertEquals(30, saved().getStopRemainingTime());
    }

    @Test
    void 更新停止が空ならnullで登録する() {
        tournamentService.createTournament(validForm());
        assertNull(saved().getStopRemainingTime());
    }

    @Test
    void 同時に同じURLが登録されて制約で弾かれたらURL重複の例外にする() {
        TournamentForm form = validForm();
        form.setUrl("spring-2099");
        when(tournamentRepository.existsTournamentByUrl("spring-2099")).thenReturn(false);
        doThrow(new DuplicateKeyException("dup")).when(tournamentRepository).insertTournament(any());

        DuplicateTournamentUrlException e = assertThrows(DuplicateTournamentUrlException.class,
                () -> tournamentService.createTournament(form));
        assertEquals(DUPLICATE_MESSAGE, e.getMessage());
    }

    @Test
    void 大会名が空白だけならエラーにする() {
        TournamentForm form = validForm();
        form.setName(" ");
        assertInvalid(form, "大会名を入力してください");
    }

    @Test
    void 大会名が256文字ならエラーにし255文字なら通る() {
        TournamentForm form = validForm();
        form.setName("あ".repeat(256));
        assertInvalid(form, "大会名は255文字以内で入力してください");

        form.setName("あ".repeat(255));
        assertDoesNotThrow(() -> tournamentService.createTournament(form));
    }

    @Test
    void 開始日時が空ならエラーにする() {
        TournamentForm form = validForm();
        form.setDate("");
        assertInvalid(form, "開始日時を入力してください");
    }

    @Test
    void 開始日時の形式が誤っていればエラーにする() {
        for (String date : new String[]{"abc", "2026-13-01T10:00"}) {
            TournamentForm form = validForm();
            form.setDate(date);
            assertInvalid(form, "開始日時の形式が正しくありません");
        }
    }

    @Test
    void 開始日時が過去ならエラーにする() {
        TournamentForm form = validForm();
        form.setDate("2000-01-01T10:00");
        assertInvalid(form, "開始日時は現在より後にしてください");
    }

    @Test
    void 制限時間がnullならエラーにする() {
        TournamentForm form = validForm();
        form.setTimeLimit(null);
        assertInvalid(form, "制限時間を入力してください");
    }

    @Test
    void 制限時間が0ならエラーにする() {
        TournamentForm form = validForm();
        form.setTimeLimit("0");
        assertInvalid(form, "制限時間は1分以上にしてください");
    }

    @Test
    void 概要が空白だけならエラーにする() {
        TournamentForm form = validForm();
        form.setDescription(" ");
        assertInvalid(form, "概要を入力してください");
    }

    @Test
    void URLの形式が誤っていればエラーにし36文字なら通る() {
        for (String url : new String[]{"a".repeat(37), "春の大会", "a/b", "a b"}) {
            TournamentForm form = validForm();
            form.setUrl(url);
            assertInvalid(form, URL_MESSAGE);
            org.mockito.Mockito.clearInvocations(tournamentRepository);
        }

        TournamentForm ok = validForm();
        ok.setUrl("a".repeat(36));
        assertDoesNotThrow(() -> tournamentService.createTournament(ok));
    }

    @Test
    void URLが使用済みならURL重複の例外にする() {
        TournamentForm form = validForm();
        form.setUrl("spring-2099");
        when(tournamentRepository.existsTournamentByUrl("spring-2099")).thenReturn(true);

        DuplicateTournamentUrlException e = assertThrows(DuplicateTournamentUrlException.class,
                () -> tournamentService.createTournament(form));
        assertEquals(DUPLICATE_MESSAGE, e.getMessage());
        verify(tournamentRepository, never()).insertTournament(any());
    }

    @Test
    void 更新停止が0ならエラーにする() {
        TournamentForm form = validForm();
        form.setStopRemainingTime("0");
        assertInvalid(form, "更新停止は1分以上にしてください");
    }

    @Test
    void 更新停止が制限時間以上ならエラーにし未満なら通る() {
        TournamentForm form = validForm();
        form.setStopRemainingTime("120");
        assertInvalid(form, "更新停止は制限時間より短くしてください");

        form.setStopRemainingTime("119");
        assertDoesNotThrow(() -> tournamentService.createTournament(form));
    }

    @Test
    void 問題を選ぶと上から順に1から番号を振って登録する() {
        tournamentService.createTournament(formWithQuestions("5", "3"));

        InOrder inOrder = inOrder(tournamentRepository);
        inOrder.verify(tournamentRepository).insertTournament(any());
        inOrder.verify(tournamentRepository).insertQuestionList(10, 5, 1);
        inOrder.verify(tournamentRepository).insertQuestionList(10, 3, 2);
    }

    @Test
    void 問題が0問でも登録する() {
        tournamentService.createTournament(validForm());

        verify(tournamentRepository, times(1)).insertTournament(any());
        verify(tournamentRepository, never()).insertQuestionList(anyInt(), anyInt(), anyInt());
    }

    @Test
    void 空の行があればエラーにする() {
        assertInvalid(formWithQuestions("3", ""), "出題する問題を選んでください");
        assertInvalid(formWithQuestions("3", "  "), "出題する問題を選んでください");
    }

    @Test
    void 数字でない値や範囲外の値ならエラーにする() {
        for (String value : List.of("abc", " 3", "2147483648")) {
            assertInvalid(formWithQuestions(value), CANNOT_USE_MESSAGE);
        }
    }

    @Test
    void 承認済みの一覧にない問題ならエラーにする() {
        assertInvalid(formWithQuestions("3", "4"), CANNOT_USE_MESSAGE);
    }

    @Test
    void 同じ問題が2回あればエラーにする() {
        assertInvalid(formWithQuestions("3", "5", "3"), "同じ問題が2回以上選ばれています");
    }

    @Test
    void 選択肢は問題名と難易度名を並べたラベルにする() {
        assertEquals(List.of(option(3, "二分探索 (やさしい)"), option(5, "最短経路 (ふつう)")),
                tournamentService.getQuestionOptions());
    }

    @Test
    void 制限時間が空白だけならエラーにする() {
        TournamentForm form = validForm();
        form.setTimeLimit("  ");
        assertInvalid(form, "制限時間を入力してください");
    }

    @Test
    void 制限時間が整数でなければエラーにする() {
        for (String value : List.of("a", "1.5", "2147483648")) {
            TournamentForm form = validForm();
            form.setTimeLimit(value);
            assertInvalid(form, "制限時間の形式が正しくありません");
        }
    }

    @Test
    void 更新停止が整数でなければエラーにする() {
        TournamentForm form = validForm();
        form.setStopRemainingTime("b");
        assertInvalid(form, "更新停止の形式が正しくありません");
    }

    @Test
    void 更新停止が空白だけならnullで登録する() {
        TournamentForm form = validForm();
        form.setStopRemainingTime("  ");
        tournamentService.createTournament(form);
        assertNull(saved().getStopRemainingTime());
    }

    @Test
    void 制限時間と更新停止の前後の空白は無視する() {
        TournamentForm form = validForm();
        form.setTimeLimit(" 120 ");
        form.setStopRemainingTime(" 30 ");
        tournamentService.createTournament(form);
        assertEquals(120, saved().getTimeLimit());
        assertEquals(30, saved().getStopRemainingTime());
    }

    private Tournament stored(int id, boolean published, String status) {
        Tournament tournament = new Tournament();
        tournament.setId(id);
        tournament.setName("大会" + id);
        tournament.setDate(OffsetDateTime.parse("2099-04-01T01:00Z"));
        tournament.setDescription("概要");
        tournament.setTimeLimit(120);
        tournament.setUrl("url-" + id);
        tournament.setStatus(status);
        tournament.setIsPublished(published);
        tournament.setIsDeleted(false);
        return tournament;
    }

    @Test
    void 一覧は状態の表示名と編集可否を詰めて返す() {
        when(tournamentRepository.selectAllForAdmin()).thenReturn(List.of(
                stored(1, false, "before"), stored(2, true, "before"),
                stored(3, true, "ongoing"), stored(4, true, "after")));

        List<TournamentViewModel> list = tournamentService.getTournaments(null);

        assertEquals(List.of(1, 2, 3, 4), list.stream().map(TournamentViewModel::getId).toList());
        assertEquals(List.of("下書き", "公開済み", "開催中", "終了"),
                list.stream().map(TournamentViewModel::getStatusLabel).toList());
        assertEquals(List.of(true, false, false, false),
                list.stream().map(TournamentViewModel::isEditable).toList());
        assertEquals("大会1", list.get(0).getName());
        assertEquals(120, list.get(0).getTimeLimit());
        assertEquals("url-1", list.get(0).getUrl());
    }

    @Test
    void 一覧は状態で絞り込める() {
        when(tournamentRepository.selectAllForAdmin()).thenReturn(List.of(
                stored(1, false, "before"), stored(2, true, "before"),
                stored(3, true, "ongoing"), stored(4, true, "after")));

        assertEquals(List.of(1), idsOf("draft"));
        assertEquals(List.of(2), idsOf("published"));
        assertEquals(List.of(3), idsOf("ongoing"));
        assertEquals(List.of(4), idsOf("ended"));
        assertEquals(List.of(1, 2, 3, 4), idsOf(""));
        assertEquals(List.of(1, 2, 3, 4), idsOf("unknown"));
    }

    private List<Integer> idsOf(String status) {
        return tournamentService.getTournaments(status).stream().map(TournamentViewModel::getId).toList();
    }

    @Test
    void 開始日時は日本時間で整形する() {
        when(tournamentRepository.selectAllForAdmin()).thenReturn(List.of(stored(1, false, "before")));

        assertEquals("2099/04/01 10:00", tournamentService.getTournaments(null).get(0).getStartAtText());
    }

    private static final String NOT_FOUND_MESSAGE = "大会が見つかりません";
    private static final String NOT_EDITABLE_MESSAGE = "編集できるのは下書きの大会だけです";

    private AdminTournamentDetailViewModel detailOf(Tournament tournament) {
        when(tournamentRepository.selectTournamentById(tournament.getId())).thenReturn(tournament);
        return tournamentService.getAdminDetail(tournament.getId());
    }

    @Test
    void 大会詳細は表示する値を詰めて返す() {
        Tournament tournament = stored(1, false, "before");
        tournament.setDescription("概要\n2行目");
        tournament.setStopRemainingTime(30);
        TournamentQuestionDto question = new TournamentQuestionDto();
        question.setQuestionOrder(1);
        question.setName("二分探索");
        question.setDifficultyName("中級");
        when(tournamentRepository.findTournamentQuestions(1)).thenReturn(List.of(question));
        when(entryUserRepository.countParticipants(1)).thenReturn(4);

        AdminTournamentDetailViewModel detail = detailOf(tournament);

        assertEquals(1, detail.getId());
        assertEquals("大会1", detail.getName());
        assertEquals("下書き", detail.getStatusLabel());
        assertEquals("2099/04/01(水) 10:00～12:00", detail.getPeriodText());
        assertEquals(120, detail.getTimeLimit());
        assertEquals("概要\n2行目", detail.getDescription());
        assertEquals("url-1", detail.getUrl());
        assertEquals("https://contests.example.com/programmingContests/url-1", detail.getEntryUrl());
        assertEquals("する(終了の30分前 11:30 から)", detail.getStopText());
        assertEquals(4, detail.getParticipantCount());
        assertEquals(1, detail.getQuestions().size());
        assertEquals(1, detail.getQuestions().get(0).getNumber());
        assertEquals("二分探索", detail.getQuestions().get(0).getName());
        assertEquals("intermediate", detail.getQuestions().get(0).getDifficultyClass());
        assertFalse(detail.isStartable());
        assertNull(detail.getRemainingText());
    }

    @Test
    void 日をまたいで終わる大会は終わりにも日付を出し更新停止がなければしないと出す() {
        Tournament tournament = stored(1, false, "before");
        tournament.setTimeLimit(15 * 60);

        AdminTournamentDetailViewModel detail = detailOf(tournament);

        assertEquals("2099/04/01(水) 10:00～2099/04/02(木) 01:00", detail.getPeriodText());
        assertEquals("しない", detail.getStopText());
    }

    @Test
    void 開始できるのは公開済みで開始日時を過ぎた大会だけ() {
        OffsetDateTime past = OffsetDateTime.now().minusMinutes(1);
        Tournament published = stored(1, true, "before");
        assertFalse(detailOf(published).isStartable());
        published.setDate(past);
        assertTrue(detailOf(published).isStartable());

        Tournament draft = stored(2, false, "before");
        draft.setDate(past);
        assertFalse(detailOf(draft).isStartable());
        Tournament ongoing = stored(3, true, "ongoing");
        ongoing.setDate(past);
        assertFalse(detailOf(ongoing).isStartable());
    }

    @Test
    void 開催中なら残り時間を分に切り上げて出す() {
        Tournament ongoing = stored(1, true, "ongoing");
        ongoing.setDate(OffsetDateTime.now().minusMinutes(20).minusSeconds(30));
        assertEquals("残り約100分", detailOf(ongoing).getRemainingText());

        ongoing.setDate(OffsetDateTime.now().minusMinutes(121));
        assertEquals("まもなく終了します", detailOf(ongoing).getRemainingText());
    }

    @Test
    void 大会詳細で大会がなければ例外() {
        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> tournamentService.getAdminDetail(99));
        assertEquals(NOT_FOUND_MESSAGE, e.getMessage());
    }

    // id 10 の下書きがあり、更新すると1件更新される状態にする
    private void givenDraft10() {
        when(tournamentRepository.selectTournamentById(10)).thenReturn(stored(10, false, "before"));
        when(tournamentRepository.updateDraftTournament(any())).thenReturn(1);
    }

    private Tournament updated() {
        ArgumentCaptor<Tournament> captor = ArgumentCaptor.forClass(Tournament.class);
        verify(tournamentRepository).updateDraftTournament(captor.capture());
        return captor.getValue();
    }

    private void assertNothingUpdated() {
        verify(tournamentRepository, never()).updateDraftTournament(any());
        verify(tournamentRepository, never()).deleteQuestionList(anyInt());
        verify(tournamentRepository, never()).insertQuestionList(anyInt(), anyInt(), anyInt());
    }

    @Test
    void 編集用のフォームに今の値が入る() {
        Tournament tournament = stored(10, false, "before");
        tournament.setStopRemainingTime(null);
        when(tournamentRepository.selectTournamentById(10)).thenReturn(tournament);
        when(tournamentRepository.selectQuestionIdsByTournamentId(10)).thenReturn(List.of(5, 3));

        TournamentForm form = tournamentService.getEditForm(10);

        assertEquals("大会10", form.getName());
        assertEquals("2099-04-01T10:00", form.getDate());
        assertEquals("120", form.getTimeLimit());
        assertEquals("概要", form.getDescription());
        assertEquals("url-10", form.getUrl());
        assertNull(form.getStopRemainingTime());
        assertEquals(List.of("5", "3"), form.getQuestionIds());
    }

    @Test
    void 編集用のフォームで更新停止があれば文字列で入る() {
        Tournament tournament = stored(10, false, "before");
        tournament.setStopRemainingTime(30);
        when(tournamentRepository.selectTournamentById(10)).thenReturn(tournament);

        assertEquals("30", tournamentService.getEditForm(10).getStopRemainingTime());
    }

    @Test
    void 編集用のフォームで大会がなければNotFound() {
        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> tournamentService.getEditForm(10));
        assertEquals(NOT_FOUND_MESSAGE, e.getMessage());
    }

    @Test
    void 編集用のフォームで下書きでなければNotEditable() {
        for (Tournament tournament : List.of(stored(10, true, "before"), stored(10, true, "ongoing"),
                stored(10, true, "after"))) {
            when(tournamentRepository.selectTournamentById(10)).thenReturn(tournament);
            TournamentNotEditableException e = assertThrows(TournamentNotEditableException.class,
                    () -> tournamentService.getEditForm(10));
            assertEquals(NOT_EDITABLE_MESSAGE, e.getMessage());
        }
    }

    @Test
    void 下書きを更新すると大会を更新し出題問題を消して入れ直す() {
        givenDraft10();
        TournamentForm form = formWithQuestions("5", "3");
        form.setName("夏の大会");
        form.setUrl("summer-2099");
        form.setStopRemainingTime("30");

        tournamentService.updateTournament(10, form);

        InOrder inOrder = inOrder(tournamentRepository);
        inOrder.verify(tournamentRepository).updateDraftTournament(any());
        inOrder.verify(tournamentRepository).deleteQuestionList(10);
        inOrder.verify(tournamentRepository).insertQuestionList(10, 5, 1);
        inOrder.verify(tournamentRepository).insertQuestionList(10, 3, 2);
        Tournament tournament = updated();
        assertEquals(10, tournament.getId());
        assertEquals("夏の大会", tournament.getName());
        assertEquals(OffsetDateTime.parse("2099-04-01T10:00+09:00"), tournament.getDate());
        assertEquals(120, tournament.getTimeLimit());
        assertEquals("概要", tournament.getDescription());
        assertEquals("summer-2099", tournament.getUrl());
        assertEquals(30, tournament.getStopRemainingTime());
    }

    @Test
    void 問題を0問にして更新すると出題問題は消すだけ() {
        givenDraft10();

        tournamentService.updateTournament(10, validForm());

        verify(tournamentRepository).deleteQuestionList(10);
        verify(tournamentRepository, never()).insertQuestionList(anyInt(), anyInt(), anyInt());
    }

    @Test
    void 今と同じURLなら重複を確認しない() {
        givenDraft10();
        TournamentForm form = validForm();
        form.setUrl("url-10");

        assertDoesNotThrow(() -> tournamentService.updateTournament(10, form));

        verify(tournamentRepository, never()).existsTournamentByUrl(anyString());
        assertEquals("url-10", updated().getUrl());
    }

    @Test
    void 更新でほかの大会のURLならDuplicateTournamentUrlException() {
        givenDraft10();
        when(tournamentRepository.existsTournamentByUrl("used-2099")).thenReturn(true);
        TournamentForm form = validForm();
        form.setUrl("used-2099");

        DuplicateTournamentUrlException e = assertThrows(DuplicateTournamentUrlException.class,
                () -> tournamentService.updateTournament(10, form));
        assertEquals(DUPLICATE_MESSAGE, e.getMessage());
        assertNothingUpdated();
    }

    @Test
    void 更新でURLが空欄なら新しいURLを振る() {
        givenDraft10();

        tournamentService.updateTournament(10, validForm());

        String url = updated().getUrl();
        assertNotEquals("url-10", url);
        assertDoesNotThrow(() -> UUID.fromString(url));
    }

    @Test
    void 更新でDuplicateKeyExceptionならDuplicateTournamentUrlException() {
        givenDraft10();
        when(tournamentRepository.updateDraftTournament(any())).thenThrow(new DuplicateKeyException("dup"));
        TournamentForm form = validForm();
        form.setUrl("race-2099");

        DuplicateTournamentUrlException e = assertThrows(DuplicateTournamentUrlException.class,
                () -> tournamentService.updateTournament(10, form));
        assertEquals(DUPLICATE_MESSAGE, e.getMessage());
        verify(tournamentRepository, never()).deleteQuestionList(anyInt());
    }

    @Test
    void 更新で大会がなければNotFoundで何も更新しない() {
        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> tournamentService.updateTournament(10, validForm()));
        assertEquals(NOT_FOUND_MESSAGE, e.getMessage());
        assertNothingUpdated();
    }

    @Test
    void 更新で公開済みならNotEditableで何も更新しない() {
        when(tournamentRepository.selectTournamentById(10)).thenReturn(stored(10, true, "before"));

        TournamentNotEditableException e = assertThrows(TournamentNotEditableException.class,
                () -> tournamentService.updateTournament(10, validForm()));
        assertEquals(NOT_EDITABLE_MESSAGE, e.getMessage());
        assertNothingUpdated();
    }

    @Test
    void 更新が0件ならNotEditableで出題問題を消さない() {
        when(tournamentRepository.selectTournamentById(10)).thenReturn(stored(10, false, "before"));
        when(tournamentRepository.updateDraftTournament(any())).thenReturn(0);

        TournamentNotEditableException e = assertThrows(TournamentNotEditableException.class,
                () -> tournamentService.updateTournament(10, formWithQuestions("5")));
        assertEquals(NOT_EDITABLE_MESSAGE, e.getMessage());
        verify(tournamentRepository, never()).deleteQuestionList(anyInt());
        verify(tournamentRepository, never()).insertQuestionList(anyInt(), anyInt(), anyInt());
    }

    @Test
    void 更新でも入力チェックが効く() {
        givenDraft10();
        TournamentForm form = validForm();
        form.setName("");

        InvalidTournamentInputException e = assertThrows(InvalidTournamentInputException.class,
                () -> tournamentService.updateTournament(10, form));
        assertEquals("大会名を入力してください", e.getMessage());
        assertNothingUpdated();
    }

    @Test
    void 更新でも出題できない問題はエラー() {
        givenDraft10();

        InvalidTournamentInputException e = assertThrows(InvalidTournamentInputException.class,
                () -> tournamentService.updateTournament(10, formWithQuestions("99")));
        assertEquals(CANNOT_USE_MESSAGE, e.getMessage());
        assertNothingUpdated();
    }

    private static final String NOT_PUBLISHABLE_MESSAGE = "公開できるのは下書きの大会だけです";

    // 公開できる下書きの大会 10（2099 年開始、問題 3 を出題）を用意する
    private void givenPublishableDraft10() {
        when(tournamentRepository.selectTournamentByIdForUpdate(10)).thenReturn(stored(10, false, "before"));
        when(tournamentRepository.selectQuestionIdsByTournamentId(10)).thenReturn(List.of(3));
        when(tournamentRepository.publishDraftTournament(10)).thenReturn(1);
    }

    private void assertNotPublishable(String message) {
        TournamentNotPublishableException e = assertThrows(TournamentNotPublishableException.class,
                () -> tournamentService.publishTournament(10));
        assertEquals(message, e.getMessage());
        // 公開できなければ、だれにも知らせない
        verifyNoInteractions(userRepository, tournamentNoticeTokenRepository, tournamentNoticeMailSender);
    }

    private User user(int id, String mail) {
        User user = new User();
        user.setId(id);
        user.setMail(mail);
        return user;
    }

    @Test
    void 公開すると利用者ごとのトークンを保存してメールを頼む() {
        givenPublishableDraft10();
        when(userRepository.getGeneralUsers()).thenReturn(List.of(user(3, "a@example.com"), user(4, "b@example.com")));
        when(urlTokenGenerator.generate()).thenReturn("raw-a", "raw-b");
        when(urlTokenGenerator.hash(anyString())).thenAnswer(invocation -> "hash of " + invocation.getArgument(0));

        tournamentService.publishTournament(10);

        ArgumentCaptor<TournamentNoticeToken> tokens = ArgumentCaptor.forClass(TournamentNoticeToken.class);
        verify(tournamentNoticeTokenRepository, times(2)).insertToken(tokens.capture());
        // DB にはトークンそのものではなくハッシュを保存する
        assertEquals(List.of("3/10/hash of raw-a", "4/10/hash of raw-b"), tokens.getAllValues().stream()
                .map(t -> t.getUserId() + "/" + t.getTournamentId() + "/" + t.getTokenHash()).toList());

        ArgumentCaptor<Tournament> tournament = ArgumentCaptor.forClass(Tournament.class);
        verify(tournamentNoticeMailSender).sendAfterCommit(tournament.capture(),
                eq(Map.of("a@example.com", "raw-a", "b@example.com", "raw-b")));
        assertEquals(10, tournament.getValue().getId());
    }

    @Test
    void 公開すると下書きを公開する() {
        givenPublishableDraft10();

        tournamentService.publishTournament(10);

        verify(tournamentRepository).publishDraftTournament(10);
    }

    @Test
    void 公開で大会がなければNotFound() {
        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> tournamentService.publishTournament(10));
        assertEquals(NOT_FOUND_MESSAGE, e.getMessage());
        verify(tournamentRepository, never()).publishDraftTournament(anyInt());
    }

    @Test
    void 公開済みや開催中なら公開できない() {
        givenPublishableDraft10();
        when(tournamentRepository.selectTournamentByIdForUpdate(10))
                .thenReturn(stored(10, true, "before"), stored(10, false, "ongoing"));

        assertNotPublishable(NOT_PUBLISHABLE_MESSAGE);
        assertNotPublishable(NOT_PUBLISHABLE_MESSAGE);
        verify(tournamentRepository, never()).publishDraftTournament(anyInt());
    }

    @Test
    void 開始日時を過ぎた大会は公開できない() {
        givenPublishableDraft10();
        Tournament started = stored(10, false, "before");
        started.setDate(OffsetDateTime.now().minusMinutes(1));
        when(tournamentRepository.selectTournamentByIdForUpdate(10)).thenReturn(started);

        assertNotPublishable("開始日時を過ぎた大会は公開できません。開始日時を変えてから公開してください");
        verify(tournamentRepository, never()).publishDraftTournament(anyInt());
    }

    @Test
    void 出題する問題がなければ公開できない() {
        givenPublishableDraft10();
        when(tournamentRepository.selectQuestionIdsByTournamentId(10)).thenReturn(List.of());

        assertNotPublishable("出題する問題がない大会は公開できません");
        verify(tournamentRepository, never()).publishDraftTournament(anyInt());
    }

    @Test
    void 出題できない問題があれば公開できない() {
        givenPublishableDraft10();
        when(tournamentRepository.existsUnusableQuestion(10)).thenReturn(true);

        assertNotPublishable("出題する問題に、承認されていないか削除された問題があります");
        verify(tournamentRepository, never()).publishDraftTournament(anyInt());
    }

    @Test
    void 公開が0件なら公開できない() {
        givenPublishableDraft10();
        when(tournamentRepository.publishDraftTournament(10)).thenReturn(0);

        assertNotPublishable(NOT_PUBLISHABLE_MESSAGE);
    }

    @Test
    void 制限時間を過ぎた大会を終了にする() {
        tournamentService.finishExpiredTournaments();

        verify(tournamentRepository).finishExpiredTournaments();
    }

    private static final String NOT_STARTABLE_MESSAGE = "開始できるのは公開済みで開催前の大会だけです";

    // 開始できる大会 10（公開済みで開催前、開始日時を1分過ぎた）を用意する
    private void givenStartableTournament10() {
        Tournament tournament = stored(10, true, "before");
        tournament.setDate(OffsetDateTime.now().minusMinutes(1));
        when(tournamentRepository.selectTournamentByIdForUpdate(10)).thenReturn(tournament);
        when(tournamentRepository.startPublishedTournament(10)).thenReturn(1);
    }

    private void assertNotStartable(String message) {
        TournamentNotStartableException e = assertThrows(TournamentNotStartableException.class,
                () -> tournamentService.startTournament(10));
        assertEquals(message, e.getMessage());
    }

    @Test
    void 開始すると公開済みの大会を開始する() {
        givenStartableTournament10();

        tournamentService.startTournament(10);

        verify(tournamentRepository).startPublishedTournament(10);
    }

    @Test
    void 開始で大会がなければNotFound() {
        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> tournamentService.startTournament(10));
        assertEquals(NOT_FOUND_MESSAGE, e.getMessage());
        verify(tournamentRepository, never()).startPublishedTournament(anyInt());
    }

    @Test
    void 下書きや開催中や終了した大会は開始できない() {
        givenStartableTournament10();
        Tournament draft = stored(10, false, "before");
        Tournament ongoing = stored(10, true, "ongoing");
        Tournament finished = stored(10, true, "after");
        for (Tournament t : List.of(draft, ongoing, finished)) {
            t.setDate(OffsetDateTime.now().minusMinutes(1));
        }
        when(tournamentRepository.selectTournamentByIdForUpdate(10)).thenReturn(draft, ongoing, finished);

        assertNotStartable(NOT_STARTABLE_MESSAGE);
        assertNotStartable(NOT_STARTABLE_MESSAGE);
        assertNotStartable(NOT_STARTABLE_MESSAGE);
        verify(tournamentRepository, never()).startPublishedTournament(anyInt());
    }

    @Test
    void 開始日時より前なら開始できない() {
        givenStartableTournament10();
        Tournament early = stored(10, true, "before");
        early.setDate(OffsetDateTime.now().plusMinutes(1));
        when(tournamentRepository.selectTournamentByIdForUpdate(10)).thenReturn(early);

        assertNotStartable("開始日時より前には開始できません");
        verify(tournamentRepository, never()).startPublishedTournament(anyInt());
    }

    @Test
    void 開始が0件なら開始できない() {
        givenStartableTournament10();
        when(tournamentRepository.startPublishedTournament(10)).thenReturn(0);

        assertNotStartable(NOT_STARTABLE_MESSAGE);
    }
}
