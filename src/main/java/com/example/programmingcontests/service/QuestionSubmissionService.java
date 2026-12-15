package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionSubmissionCountDto;
import com.example.programmingcontests.dto.UserQuestionAnswerDto;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 利用者が大会中に解答を提出する処理。 */
@Service
public class QuestionSubmissionService {
    private static final int SOURCE_CODE_MAX_LENGTH = 65536;

    private final TournamentRepository tournamentRepository;
    private final QuestionSolveRepository questionSolveRepository;
    private final LanguageRepository languageRepository;

    public QuestionSubmissionService(TournamentRepository tournamentRepository,
                                     QuestionSolveRepository questionSolveRepository,
                                     LanguageRepository languageRepository) {
        this.tournamentRepository = tournamentRepository;
        this.questionSolveRepository = questionSolveRepository;
        this.languageRepository = languageRepository;
    }

    // 解答を1回だけ保存する。提出できる状態かどうかは、確認と保存のあいだに変わらないように UPDATE の条件で確かめる
    @Transactional
    public QuestionSubmissionViewModel submit(String url, int questionId, int userId, QuestionRunForm form) {
        validate(form);

        Tournament tournament = tournamentRepository.selectPublishedTournamentByUrl(url);
        if (tournament == null) {
            throw new SubmissionQuestionNotFoundException("問題が見つかりません");
        }
        int tournamentId = tournament.getId();
        // エントリーした利用者が問題を開いたときに作られる行。なければ提出できない
        UserQuestionAnswerDto answer = questionSolveRepository.selectUserAnswer(userId, tournamentId, questionId);
        if (answer == null) {
            throw new SubmissionQuestionNotFoundException("問題が見つかりません");
        }
        throwIfSubmitted(answer);

        int updated = questionSolveRepository.submitAnswer(
                userId, tournamentId, questionId, form.getLanguageId(), form.getSourceCode());
        if (updated == 0) {
            // 確認のあとに別のタブなどから提出されていれば、提出済みとして扱う
            throwIfSubmitted(questionSolveRepository.selectUserAnswer(userId, tournamentId, questionId));
            throw new SubmissionClosedException("提出の受付は終了しました");
        }

        QuestionSubmissionCountDto count = questionSolveRepository.selectSubmissionCount(userId, tournamentId);
        return new QuestionSubmissionViewModel(count.getSubmittedCount(), count.getQuestionCount());
    }

    private void validate(QuestionRunForm form) {
        String sourceCode = form.getSourceCode();
        if (sourceCode == null || sourceCode.isBlank()) {
            throw new InvalidSubmissionInputException("コードを入力してください");
        }
        if (sourceCode.codePointCount(0, sourceCode.length()) > SOURCE_CODE_MAX_LENGTH) {
            throw new InvalidSubmissionInputException("コードは65536文字以内にしてください");
        }
        if (form.getLanguageId() == null || languageRepository.getLanguageById(form.getLanguageId()) == null) {
            throw new InvalidSubmissionInputException("言語を選んでください");
        }
    }

    private void throwIfSubmitted(UserQuestionAnswerDto answer) {
        if (answer != null && answer.getSubmittedAt() != null) {
            throw new QuestionAlreadySubmittedException("この問題は提出済みです。提出した解答は変更できません");
        }
    }
}
