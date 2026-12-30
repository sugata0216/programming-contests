package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.repository.RankingRepository;
import com.example.programmingcontests.repository.TournamentEntryRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.TournamentDetailViewModel;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 利用者側の大会詳細、エントリー、辞退を担当する。 */
@Service
public class TournamentEntryService {
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy年M月d日(E) HH:mm", Locale.JAPANESE);

    private final TournamentRepository tournamentRepository;
    private final TournamentEntryRepository tournamentEntryRepository;
    private final RankingRepository rankingRepository;

    public TournamentEntryService(
            TournamentRepository tournamentRepository,
            TournamentEntryRepository tournamentEntryRepository,
            RankingRepository rankingRepository) {
        this.tournamentRepository = tournamentRepository;
        this.tournamentEntryRepository = tournamentEntryRepository;
        this.rankingRepository = rankingRepository;
    }

    @Transactional(readOnly = true)
    public TournamentDetailViewModel getTournamentDetail(String url, int userId) {
        Tournament tournament = tournamentRepository.selectPublishedTournamentByUrl(url);
        if (tournament == null) {
            return null;
        }

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime confirmationTime = tournament.getDate().minusMinutes(30);
        ZonedDateTime start = tournament.getDate().atZoneSameInstant(JST);
        boolean finished = "after".equals(tournament.getStatus());
        boolean entered = tournamentEntryRepository.isEntered(url, userId);
        List<String> languages = tournamentRepository.selectAllLanguageNames();

        TournamentDetailViewModel viewModel = new TournamentDetailViewModel();
        viewModel.setId(tournament.getId());
        viewModel.setName(tournament.getName());
        viewModel.setUrl(tournament.getUrl());
        viewModel.setStartDate(tournament.getDate());
        viewModel.setDateText(start.format(DATE_FORMAT) + "～"
                + start.plusMinutes(tournament.getTimeLimit()).format(DATE_FORMAT));
        viewModel.setLanguagesText(languages.stream()
                .collect(Collectors.joining("・")));
        viewModel.setTimeLimit(tournament.getTimeLimit());
        viewModel.setDescription(tournament.getDescription());
        viewModel.setEntered(entered);
        viewModel.setConfirmed(entered && !now.isBefore(confirmationTime));
        viewModel.setEntryOpen("before".equals(tournament.getStatus())
                && tournament.getDate().isAfter(now));
        viewModel.setWithdrawalOpen(entered
                && "before".equals(tournament.getStatus())
                && now.isBefore(confirmationTime));
        viewModel.setOngoing("ongoing".equals(tournament.getStatus()));
        viewModel.setFinished(finished);
        viewModel.setResultPublished(finished && rankingRepository.existsPublishedRanking(tournament.getId()));
        return viewModel;
    }

    @Transactional
    public boolean enterTournament(String url, int userId) {
        Tournament tournament = tournamentRepository.selectPublishedTournamentByUrl(url);
        if (tournament == null
                || !"before".equals(tournament.getStatus())
                || !tournament.getDate().isAfter(OffsetDateTime.now())) {
            return false;
        }

        return tournamentEntryRepository.insertIfOpen(url, userId) == 1;
    }

    @Transactional
    public boolean withdrawTournament(String url, int userId) {
        Tournament tournament = tournamentRepository.selectPublishedTournamentByUrl(url);
        if (tournament == null
                || !"before".equals(tournament.getStatus())
                || !tournament.getDate()
                .isAfter(OffsetDateTime.now().plusMinutes(30))) {
            return false;
        }

        return tournamentEntryRepository.deleteBeforeConfirmation(url, userId) == 1;
    }
}