package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.dto.TournamentHistoryDetailDto;
import com.example.programmingcontests.dto.TournamentHistoryDto;
import com.example.programmingcontests.dto.TournamentQuestionDto;
import com.example.programmingcontests.exception.TournamentHistoryNotFoundException;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.RankingViewModel;
import com.example.programmingcontests.viewmodel.TournamentHistoryDetailViewModel;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import com.example.programmingcontests.viewmodel.TournamentQuestionViewModel;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
    /** 詳細の開催日時の形式。例「2024/07/21(日) 13:00」 */
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy/MM/dd(E) HH:mm", Locale.JAPANESE);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    /** 難易度の名前と、画面で色を付けるクラス(history-detail.css) */
    private static final Map<String, String> DIFFICULTY_CLASSES = Map.of(
            "初級", "beginner", "中級", "intermediate", "上級", "advanced", "超級", "expert");
    private static final List<String> TOP_ITEM_CLASSES = List.of("rank-first", "rank-second", "rank-third");
    private static final List<String> TOP_NUMBER_CLASSES = List.of("first", "second", "third");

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

    /**
     * 大会履歴詳細(運営側)の画面に渡す値を作る。終了した公開済みの大会でなければ例外を投げる。
     * 順位は rankings の確定した値を使い、公開前のものも含める。
     */
    public TournamentHistoryDetailViewModel getDetail(String url) {
        TournamentHistoryDetailDto dto = tournamentRepository.findHistoryDetail(url);
        if (dto == null) {
            throw new TournamentHistoryNotFoundException("大会が見つかりません。");
        }
        List<RankingDto> rankings = tournamentRepository.findTopRankings(dto.getId());
        List<TournamentQuestionDto> questions = tournamentRepository.findTournamentQuestions(dto.getId());

        TournamentHistoryDetailViewModel viewModel = new TournamentHistoryDetailViewModel();
        viewModel.setId(dto.getId());
        viewModel.setName(dto.getName());
        viewModel.setDateText(dateText(dto.getStartAt(), dto.getTimeLimit()));
        viewModel.setParticipantCount(dto.getParticipantCount());
        viewModel.setResultPublished(dto.isResultPublished());
        viewModel.setRankings(rankings.stream().map(HistoryService::toViewModel).toList());
        viewModel.setQuestions(IntStream.range(0, questions.size())
                .mapToObj(i -> toViewModel(i + 1, questions.get(i)))
                .toList());
        return viewModel;
    }

    /** 開催日時を日本時間で「開始～終了」にする。終了の日付が違えば、終了にも日付を付ける */
    static String dateText(OffsetDateTime startAt, int timeLimit) {
        ZonedDateTime start = startAt.atZoneSameInstant(JST);
        ZonedDateTime end = start.plusMinutes(timeLimit);
        String endText = end.toLocalDate().equals(start.toLocalDate())
                ? end.format(TIME_FORMAT)
                : end.format(DATE_TIME_FORMAT);
        return start.format(DATE_TIME_FORMAT) + "～" + endText;
    }

    /** 3桁区切りにし、小数があるときだけ小数第1位まで出す。例「1,400」「49.5」 */
    private static String scoreText(BigDecimal score) {
        return new DecimalFormat("#,##0.#").format(score);
    }

    static RankingViewModel toViewModel(RankingDto dto) {
        int rank = dto.getRank();
        boolean top = rank <= TOP_ITEM_CLASSES.size();
        RankingViewModel viewModel = new RankingViewModel();
        viewModel.setRank(rank);
        viewModel.setUserName(dto.getUserName());
        viewModel.setScoreText(scoreText(dto.getScore()));
        viewModel.setItemClass(top ? TOP_ITEM_CLASSES.get(rank - 1) : "");
        viewModel.setNumberClass(top ? TOP_NUMBER_CLASSES.get(rank - 1) : "");
        viewModel.setCrown(rank == 1);
        return viewModel;
    }

    static TournamentQuestionViewModel toViewModel(int number, TournamentQuestionDto dto) {
        TournamentQuestionViewModel viewModel = new TournamentQuestionViewModel();
        viewModel.setNumber(number);
        viewModel.setId(dto.getId());
        viewModel.setName(dto.getName());
        viewModel.setStatement(dto.getStatement());
        viewModel.setDifficultyName(dto.getDifficultyName());
        viewModel.setDifficultyClass(DIFFICULTY_CLASSES.getOrDefault(dto.getDifficultyName(), ""));
        viewModel.setLinkable(dto.isApproved() && !dto.isDeleted());
        return viewModel;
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

    /**
     * 大会履歴詳細(利用者側)。結果が公開済みの大会だけ見せる。
     * 未公開の大会は、存在を知らせないよう「見つからない」と同じ扱いにする。
     */
    public TournamentHistoryDetailViewModel getUserDetail(String url, int userId) {
        TournamentHistoryDetailDto dto = findDetailOrThrow(url);
        if (!dto.isResultPublished()) {
            throw new TournamentHistoryNotFoundException("大会が見つかりません。");
        }
        TournamentHistoryDetailViewModel viewModel = createDetail(dto);
        RankingDto mine = tournamentRepository.findRanking(dto.getId(), userId);
        viewModel.setMyRanking(mine == null ? null : toViewModel(mine));
        return viewModel;
    }

    private TournamentHistoryDetailDto findDetailOrThrow(String url) {
        TournamentHistoryDetailDto dto = tournamentRepository.findHistoryDetail(url);
        if (dto == null) {
            throw new TournamentHistoryNotFoundException("大会が見つかりません。");
        }
        return dto;
    }

    private TournamentHistoryDetailViewModel createDetail(TournamentHistoryDetailDto dto) {
        List<RankingDto> rankings = tournamentRepository.findTopRankings(dto.getId());
        List<TournamentQuestionDto> questions = tournamentRepository.findTournamentQuestions(dto.getId());

        TournamentHistoryDetailViewModel viewModel = new TournamentHistoryDetailViewModel();
        viewModel.setName(dto.getName());
        viewModel.setDateText(dateText(dto.getStartAt(), dto.getTimeLimit()));
        viewModel.setParticipantCount(dto.getParticipantCount());
        viewModel.setResultPublished(dto.isResultPublished());
        viewModel.setRankings(rankings.stream().map(HistoryService::toViewModel).toList());
        viewModel.setQuestions(IntStream.range(0, questions.size())
                .mapToObj(i -> toViewModel(i + 1, questions.get(i)))
                .toList());
        return viewModel;
    }
}
