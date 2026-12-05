package com.example.programmingcontests.service;

import com.example.programmingcontests.common.AppZone;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.repository.TournamentRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistoryService {

    private final TournamentRepository tournamentRepository;
    private final int historyYears;

    public HistoryService(TournamentRepository tournamentRepository,
                          @Value("${app.history.years:4}") int historyYears) {
        this.tournamentRepository = tournamentRepository;
        this.historyYears = historyYears;
    }

    /** 年度の選択肢(今年度を含む過去 historyYears 年度分、新しい順) */
    public List<Integer> years() {
        int current = yearOf(LocalDate.now(AppZone.JST));
        int oldest = current - (historyYears - 1);
        return IntStream.rangeClosed(oldest, current)
                .boxed()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    /** 選択肢にある年度ならそのまま返し、そうでなければ null(=すべての年度) */
    public Integer selectableYear(Integer year) {
        return years().contains(year) ? year : null;
    }

    /** 大会名・年度で絞り込む。year が null なら、対象の全年度 */
    @Transactional(readOnly = true)
    public List<Tournament> search(String keyword, Integer year) {
        List<Integer> years = years();
        int newest = years.get(0);
        int oldest = years.get(years.size() - 1);

        Integer selected = selectableYear(year);
        int fromYear = selected != null ? selected : oldest;
        int toYear = selected != null ? selected : newest;

        return tournamentRepository.findHistory(yearStart(fromYear), yearStart(toYear + 1), keyword);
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
        return LocalDate.of(year, 1, 1).atStartOfDay(AppZone.JST).toOffsetDateTime();
    }
}