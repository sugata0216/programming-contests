package com.example.programmingcontests.viewmodel;

import com.example.programmingcontests.dto.TournamentProblemDto;
import java.util.List;
import lombok.Data;

@Data
public class TournamentProblemListViewModel {
    private String tournamentName;
    private String tournamentUrl;
    private List<DifficultyViewModel> difficulties;
    private List<TournamentProblemDto> problems;
}