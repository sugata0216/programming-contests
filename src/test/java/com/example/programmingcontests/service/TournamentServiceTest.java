package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.TournamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TournamentServiceTest {
    private static final String DUPLICATE_MESSAGE =
            "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります";
    private static final String URL_MESSAGE = "URLは英数字・ハイフン・アンダースコアの36文字以内で入力してください";

    private TournamentRepository tournamentRepository;
    private TournamentService tournamentService;

    @BeforeEach
    void setUp() {
        tournamentRepository = mock(TournamentRepository.class);
        tournamentService = new TournamentService(tournamentRepository);
    }

    private TournamentForm validForm() {
        TournamentForm form = new TournamentForm();
        form.setName("春の大会");
        form.setDate("2099-04-01T10:00");
        form.setTimeLimit(120);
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
            TournamentService service = new TournamentService(repo);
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
        form.setStopRemainingTime(30);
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
        form.setTimeLimit(0);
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
        form.setStopRemainingTime(0);
        assertInvalid(form, "更新停止は1分以上にしてください");
    }

    @Test
    void 更新停止が制限時間以上ならエラーにし未満なら通る() {
        TournamentForm form = validForm();
        form.setStopRemainingTime(120);
        assertInvalid(form, "更新停止は制限時間より短くしてください");

        form.setStopRemainingTime(119);
        assertDoesNotThrow(() -> tournamentService.createTournament(form));
    }
}
