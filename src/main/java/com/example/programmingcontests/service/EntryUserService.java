package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.ParticipantDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.repository.EntryUserRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.ParticipantPageViewModel;
import com.example.programmingcontests.viewmodel.ParticipantViewModel;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Service
public class EntryUserService {
    private static final int PAGE_SIZE = 8;
    private static final ZoneId ZONE = ZoneId.of("Asia/Tokyo");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd H:mm");

    private final EntryUserRepository entryUserRepository;
    private final TournamentRepository tournamentRepository;

    public EntryUserService(EntryUserRepository entryUserRepository, TournamentRepository tournamentRepository) {
        this.entryUserRepository = entryUserRepository;
        this.tournamentRepository = tournamentRepository;
    }

    // 参加者一覧の1ページ分。page が範囲外なら、最初か最後のページを返す
    public ParticipantPageViewModel getParticipantPage(int tournamentId, int page) {
        Tournament tournament = tournamentRepository.selectTournamentById(tournamentId);
        if (tournament == null) {
            throw new TournamentNotFoundException("大会が見つかりません");
        }
        int totalCount = entryUserRepository.countParticipants(tournamentId);
        // 切り上げの割り算。0人でも1ページとする
        int totalPages = Math.max(1, (totalCount + PAGE_SIZE - 1) / PAGE_SIZE);
        int currentPage = Math.max(1, Math.min(page, totalPages));
        int offset = (currentPage - 1) * PAGE_SIZE;

        ParticipantPageViewModel viewModel = new ParticipantPageViewModel();
        viewModel.setTournamentId(tournamentId);
        viewModel.setTournamentName(tournament.getName());
        viewModel.setTotalCount(totalCount);
        viewModel.setParticipants(toViewModels(
                entryUserRepository.selectParticipants(tournamentId, PAGE_SIZE, offset), offset));
        viewModel.setCurrentPage(currentPage);
        viewModel.setTotalPages(totalPages);
        viewModel.setPageNumbers(pageNumbers(currentPage, totalPages));
        return viewModel;
    }

    private List<ParticipantViewModel> toViewModels(List<ParticipantDto> participants, int offset) {
        List<ParticipantViewModel> list = new ArrayList<>();
        for (ParticipantDto participant : participants) {
            ParticipantViewModel viewModel = new ParticipantViewModel();
            viewModel.setNo(offset + list.size() + 1);
            viewModel.setName(participant.getName());
            viewModel.setMail(participant.getMail());
            viewModel.setEnteredAtText(participant.getEnteredAt().atZoneSameInstant(ZONE).format(DATE_FORMAT));
            list.add(viewModel);
        }
        return list;
    }

    // 今のページを中心に最大3つ。端のページでは寄せて3つにする
    private List<Integer> pageNumbers(int currentPage, int totalPages) {
        int first = Math.max(1, Math.min(currentPage - 1, totalPages - 2));
        int last = Math.min(totalPages, first + 2);
        return IntStream.rangeClosed(first, last).boxed().toList();
    }
}
