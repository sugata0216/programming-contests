package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.TournamentProblemDto;
import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.repository.TournamentEntryRepository;
import com.example.programmingcontests.repository.TournamentProblemRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.DifficultyViewModel;
import com.example.programmingcontests.viewmodel.TournamentProblemListViewModel;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TournamentProblemListService {
    private final TournamentRepository tournamentRepository;
    private final TournamentEntryRepository tournamentEntryRepository;
    private final TournamentProblemRepository tournamentProblemRepository;

    public TournamentProblemListService(
            TournamentRepository tournamentRepository,
            TournamentEntryRepository tournamentEntryRepository,
            TournamentProblemRepository tournamentProblemRepository) {
        this.tournamentRepository = tournamentRepository;
        this.tournamentEntryRepository = tournamentEntryRepository;
        this.tournamentProblemRepository = tournamentProblemRepository;
    }

    @Transactional(readOnly = true)
    public TournamentProblemListViewModel getProblemList(String url, int userId) {
        Tournament tournament =
                tournamentRepository.selectPublishedTournamentByUrl(url);

        // 公開済みの大会が存在し、かつ利用者がエントリー済みの場合だけ一覧を表示する
        if (tournament == null || !tournamentEntryRepository.isEntered(url, userId)) {
            return null;
        }

        List<TournamentProblemDto> problems =
                tournamentProblemRepository.selectProblems(tournament.getId(), userId);
        problems.forEach(problem ->
                problem.setDifficultyClass(styleClass(problem.getDifficultyName())));

        List<DifficultyViewModel> difficulties =
                tournamentProblemRepository.selectAllDifficulties()
                        .stream()
                        .map(this::toViewModel)
                        .toList();

        TournamentProblemListViewModel viewModel =
                new TournamentProblemListViewModel();
        viewModel.setTournamentName(tournament.getName());
        viewModel.setTournamentUrl(tournament.getUrl());
        viewModel.setDifficulties(difficulties);
        viewModel.setProblems(problems);

        return viewModel;
    }

    private DifficultyViewModel toViewModel(Difficulty difficulty) {
        DifficultyViewModel viewModel = new DifficultyViewModel();
        viewModel.setName(difficulty.getName());
        viewModel.setEstimatedDuration(difficulty.getEstimatedDuration());
        viewModel.setStyleClass(styleClass(difficulty.getName()));
        return viewModel;
    }

    private String styleClass(String difficultyName) {
        return switch (difficultyName) {
            case "初級" -> "beginner";
            case "中級" -> "intermediate";
            case "上級" -> "advanced";
            case "超級" -> "expert";
            default -> "";
        };
    }
}