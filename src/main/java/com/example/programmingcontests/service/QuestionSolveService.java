package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.QuestionImageDto;
import com.example.programmingcontests.dto.QuestionSolveDetailDto;
import com.example.programmingcontests.dto.UserQuestionAnswerDto;
import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.repository.QuestionSolveRepository;
import com.example.programmingcontests.repository.TournamentEntryRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.LanguageOptionViewModel;
import com.example.programmingcontests.viewmodel.QuestionSolveViewModel;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionSolveService {
    private final TournamentRepository tournamentRepository;
    private final TournamentEntryRepository tournamentEntryRepository;
    private final QuestionSolveRepository questionSolveRepository;
    private final LanguageService languageService;
    private String tournamentName;
    private String remainingTimeText;
    private int questionOrder;
    private String difficultyName;
    private List<QuestionImageDto> images;

    public QuestionSolveService(
            TournamentRepository tournamentRepository,
            TournamentEntryRepository tournamentEntryRepository,
            QuestionSolveRepository questionSolveRepository,
            LanguageService languageService) {
        this.tournamentRepository = tournamentRepository;
        this.tournamentEntryRepository = tournamentEntryRepository;
        this.questionSolveRepository = questionSolveRepository;
        this.languageService = languageService;
    }

    @Transactional
    public QuestionSolveViewModel getQuestionDetail(
            String url, int questionId, int userId) {
        Tournament tournament =
                tournamentRepository.selectPublishedTournamentByUrl(url);

        if (tournament == null
                || !"ongoing".equals(tournament.getStatus())
                || !tournamentEntryRepository.isEntered(url, userId)) {
            return null;
        }

        QuestionSolveDetailDto question =
                questionSolveRepository.selectQuestionDetail(
                        tournament.getId(), questionId);
        if (question == null) {
            return null;
        }

        // 初回表示時に解答行を作成する。既存の解答は上書きしない。
        questionSolveRepository.insertUserQuestionIfAbsent(
                userId, questionId, tournament.getId());

        UserQuestionAnswerDto answer =
                questionSolveRepository.selectUserAnswer(
                        userId, tournament.getId(), questionId);

        List<LanguageOptionViewModel> languages =
                languageService.getAllLanguages().stream()
                        .map(this::toLanguageOption)
                        .toList();

        QuestionSolveViewModel viewModel = new QuestionSolveViewModel();
        viewModel.setTournamentUrl(tournament.getUrl());
        viewModel.setTournamentName(tournament.getName());
        viewModel.setRemainingTimeText(remainingTimeText(tournament));
        viewModel.setQuestionId(question.getId());
        viewModel.setQuestionOrder(question.getQuestionOrder());
        viewModel.setQuestionName(question.getName());
        viewModel.setDifficultyName(question.getDifficultyName());
        viewModel.setStatement(question.getStatement());
        viewModel.setExplanationInput(question.getExplanationInput());
        viewModel.setExplanationOutput(question.getExplanationOutput());
        viewModel.setSections(questionSolveRepository.selectSections(questionId));
        viewModel.setSampleTestCases(
                questionSolveRepository.selectSampleTestCases(questionId));
        viewModel.setImages(questionSolveRepository.selectImages(questionId));
        viewModel.setLanguages(languages);

        if (answer != null) {
            viewModel.setAnswerCode(answer.getAnswer());
            viewModel.setSelectedLanguageId(answer.getLanguageId());
            viewModel.setSubmitted(answer.getSubmittedAt() != null);
        }

        if (viewModel.getSelectedLanguageId() == null && !languages.isEmpty()) {
            viewModel.setSelectedLanguageId(languages.get(0).getId());
        }

        return viewModel;
    }

    private LanguageOptionViewModel toLanguageOption(Language language) {
        LanguageOptionViewModel viewModel = new LanguageOptionViewModel();
        viewModel.setId(language.getId());
        viewModel.setName(language.getName());
        viewModel.setJudge0LanguageId(language.getJudge0LanguageId());
        return viewModel;
    }

    private String remainingTimeText(Tournament tournament) {
        OffsetDateTime endAt =
                tournament.getDate().plusMinutes(tournament.getTimeLimit());
        Duration remaining = Duration.between(OffsetDateTime.now(), endAt);

        if (remaining.isNegative() || remaining.isZero()) {
            return "00:00";
        }

        long minutes = remaining.toMinutes();
        return "%02d:%02d".formatted(minutes / 60, minutes % 60);
    }
}