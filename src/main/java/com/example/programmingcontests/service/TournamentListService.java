package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.TournamentListDto;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import com.example.programmingcontests.viewmodel.TournamentListViewModel;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class TournamentListService {

    /** 日本時間。画面に出す日付の計算に使う */
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");

    /** 画面に出す開催日の形式。例「2026年8月3日(月)」 */
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy年M月d日(E)", Locale.JAPANESE);

    private final TournamentRepository tournamentRepository;

    public TournamentListService(TournamentRepository tournamentRepository) {
        this.tournamentRepository = tournamentRepository;
    }

    /** 開催予定・開催中の大会を、画面に渡す形(ViewModel)にして返す。userId は null 可 */
    public List<TournamentListViewModel> getActiveTournaments(Integer userId) {
        return tournamentRepository.findActive(userId).stream()
                .map(TournamentListService::toViewModel)
                .toList();
    }

    /** DTO → ViewModel の詰め替え。このとき、開催日を日本時間で整形する */
    static TournamentListViewModel toViewModel(TournamentListDto dto) {
        String startDateText = dto.getStartAt()
                .atZoneSameInstant(JST)
                .format(DATE_FORMAT);
        TournamentListViewModel viewModel = new TournamentListViewModel();
        viewModel.setName(dto.getName());
        viewModel.setUrl(dto.getUrl());
        viewModel.setStartDateText(startDateText);
        viewModel.setOngoing("ongoing".equals(dto.getStatus()));
        viewModel.setEntered(dto.isEntered());
        return viewModel;
    }
}