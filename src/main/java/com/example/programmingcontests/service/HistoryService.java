package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.TournamentHistoryDto;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HistoryService {

    /** 日本時間。年度の区切りと、画面に出す日付の計算に使う */
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");
    private static final int HISTORY_YEARS = 4;

    /** 画面に出す開催日の形式。例「2026年8月3日(月)」 */
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy年M月d日(E)", Locale.JAPANESE);

    private final TournamentRepository tournamentRepository;

    public HistoryService(TournamentRepository tournamentRepository) {
        this.tournamentRepository = tournamentRepository;
    }

    /** 年度の選択肢(今年度を含む過去 historyYears 年度分、新しい順) */
    public List<Integer> years() {
        int current = yearOf(LocalDate.now(JST));
        int oldest = current - (HISTORY_YEARS - 1);
        return IntStream.rangeClosed(oldest, current)
                .boxed()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    /** 選択肢にある年度ならそのまま返し、そうでなければ null(=すべての年度) */
    public Integer selectableYear(Integer year) {
        return years().contains(year) ? year : null;
    }

    /**
     * 画面から受け取った年度の文字列を確かめる。選択肢にある年度ならその年度を、
     * 空・数字でない・選択肢にない年度なら null(=すべての年度)を返す
     */
    public Integer parseSelectableYear(String year) {
        if (year == null || !year.matches("\\d{1,9}")) {
            return null;
        }
        return selectableYear(Integer.valueOf(year));
    }

    /** 大会名・年度で絞り込み、画面に渡す形(ViewModel)にして返す。year が null なら、対象の全年度 */
    public List<TournamentHistoryViewModel> search(String keyword, Integer year) {
        List<Integer> years = years();
        int newest = years.get(0);
        int oldest = years.get(years.size() - 1);

        Integer selected = selectableYear(year);
        int fromYear = selected != null ? selected : oldest;
        int toYear = selected != null ? selected : newest;

        List<TournamentHistoryDto> dtos =
                tournamentRepository.findHistory(yearStart(fromYear), yearStart(toYear + 1), keyword);

        return dtos.stream()
                .map(HistoryService::toViewModel)
                .toList();
    }

    /** DTO → ViewModel の詰め替え。このとき、開催日を日本時間で整形する */
    static TournamentHistoryViewModel toViewModel(TournamentHistoryDto dto) {
        String startDateText = dto.getStartAt()
                .atZoneSameInstant(JST)
                .format(DATE_FORMAT);
        TournamentHistoryViewModel viewModel = new TournamentHistoryViewModel();
        viewModel.setName(dto.getName());
        viewModel.setUrl(dto.getUrl());
        viewModel.setStartDateText(startDateText);
        viewModel.setResultPublished(dto.isResultPublished());
        return viewModel;
    }

    /**
     * 日付が何年度か。現在は「1月1日〜12月31日」を1年度とする。
     * 例:2026/3/31 → 2026年度。年度の決め方を変えるときは、yearOf と yearStart だけ直す。
     */
    static int yearOf(LocalDate date) {
        return date.getYear();
    }

    /** その年度の始まり(1月1日 0時・日本時間) */
    static OffsetDateTime yearStart(int year) {
        return LocalDate.of(year, 1, 1).atStartOfDay(JST).toOffsetDateTime();
    }
}
