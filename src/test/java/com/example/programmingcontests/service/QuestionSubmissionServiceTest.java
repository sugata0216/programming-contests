package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionSubmissionCountDto;
import com.example.programmingcontests.dto.UserQuestionAnswerDto;
import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.InvalidSubmissionInputException;
import com.example.programmingcontests.exception.QuestionAlreadySubmittedException;
import com.example.programmingcontests.exception.SubmissionClosedException;
import com.example.programmingcontests.exception.SubmissionQuestionNotFoundException;
import com.example.programmingcontests.form.QuestionRunForm;
import com.example.programmingcontests.repository.LanguageRepository;
import com.example.programmingcontests.repository.QuestionSolveRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.QuestionSubmissionViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuestionSubmissionServiceTest {
    private TournamentRepository tournamentRepository;
    private QuestionSolveRepository questionSolveRepository;
    private LanguageRepository languageRepository;
    private QuestionSubmissionService service;

    // 利用者 7 が、大会 10（url は spring）の問題 3 を開いていて、まだ提出していない
    @BeforeEach
    void setUp() {
        tournamentRepository = mock(TournamentRepository.class);
        questionSolveRepository = mock(QuestionSolveRepository.class);
        languageRepository = mock(LanguageRepository.class);
        service = new QuestionSubmissionService(tournamentRepository, questionSolveRepository, languageRepository);

        Tournament tournament = new Tournament();
        tournament.setId(10);
        when(tournamentRepository.selectPublishedTournamentByUrl("spring")).thenReturn(tournament);
        when(questionSolveRepository.selectUserAnswer(7, 10, 3)).thenReturn(new UserQuestionAnswerDto());
        when(languageRepository.getLanguageById(1)).thenReturn(new Language());
    }

    private QuestionRunForm form(Integer languageId, String sourceCode) {
        QuestionRunForm form = new QuestionRunForm();
        form.setLanguageId(languageId);
        form.setSourceCode(sourceCode);
        return form;
    }

    private UserQuestionAnswerDto submitted() {
        UserQuestionAnswerDto answer = new UserQuestionAnswerDto();
        answer.setSubmittedAt(OffsetDateTime.now());
        return answer;
    }

    private void assertFails(Class<? extends RuntimeException> type, String message, QuestionRunForm form) {
        assertEquals(message, assertThrows(type, () -> service.submit("spring", 3, 7, form)).getMessage());
    }

    private void assertNotSaved() {
        verify(questionSolveRepository, never()).submitAnswer(anyInt(), anyInt(), anyInt(), anyInt(), any());
    }

    @Test
    void 提出すると解答を保存して提出数を返す() {
        when(questionSolveRepository.submitAnswer(7, 10, 3, 1, "print(1)")).thenReturn(1);
        QuestionSubmissionCountDto count = new QuestionSubmissionCountDto();
        count.setSubmittedCount(2);
        count.setQuestionCount(5);
        when(questionSolveRepository.selectSubmissionCount(7, 10)).thenReturn(count);

        assertEquals(new QuestionSubmissionViewModel(2, 5), service.submit("spring", 3, 7, form(1, "print(1)")));
    }

    @Test
    void コードが空なら提出できない() {
        assertFails(InvalidSubmissionInputException.class, "コードを入力してください", form(1, null));
        assertFails(InvalidSubmissionInputException.class, "コードを入力してください", form(1, " \n"));
        assertNotSaved();
    }

    @Test
    void コードは65536文字まで提出できる() {
        when(questionSolveRepository.submitAnswer(anyInt(), anyInt(), anyInt(), anyInt(), any())).thenReturn(1);
        when(questionSolveRepository.selectSubmissionCount(7, 10)).thenReturn(new QuestionSubmissionCountDto());

        service.submit("spring", 3, 7, form(1, "a".repeat(65536)));
        assertFails(InvalidSubmissionInputException.class, "コードは65536文字以内にしてください", form(1, "a".repeat(65537)));
    }

    @Test
    void 言語がないか存在しなければ提出できない() {
        assertFails(InvalidSubmissionInputException.class, "言語を選んでください", form(null, "x"));
        assertFails(InvalidSubmissionInputException.class, "言語を選んでください", form(99, "x"));
        assertNotSaved();
    }

    @Test
    void 大会がないか問題を開いていなければ見つからない() {
        when(questionSolveRepository.selectUserAnswer(7, 10, 3)).thenReturn(null);
        assertFails(SubmissionQuestionNotFoundException.class, "問題が見つかりません", form(1, "x"));

        when(tournamentRepository.selectPublishedTournamentByUrl("spring")).thenReturn(null);
        assertFails(SubmissionQuestionNotFoundException.class, "問題が見つかりません", form(1, "x"));
        assertNotSaved();
    }

    @Test
    void 提出済みなら提出できない() {
        when(questionSolveRepository.selectUserAnswer(7, 10, 3)).thenReturn(submitted());

        assertFails(QuestionAlreadySubmittedException.class, "この問題は提出済みです。提出した解答は変更できません", form(1, "x"));
        assertNotSaved();
    }

    @Test
    void 確認のあとに提出されていたら提出済みになる() {
        when(questionSolveRepository.selectUserAnswer(7, 10, 3)).thenReturn(new UserQuestionAnswerDto(), submitted());

        assertFails(QuestionAlreadySubmittedException.class, "この問題は提出済みです。提出した解答は変更できません", form(1, "x"));
    }

    @Test
    void 未提出のまま更新が0件なら受付終了になる() {
        assertFails(SubmissionClosedException.class, "提出の受付は終了しました", form(1, "x"));
    }
}
