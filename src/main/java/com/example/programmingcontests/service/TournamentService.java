package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.TournamentQuestionDto;
import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.exception.TournamentNotEditableException;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentNotPublishableException;
import com.example.programmingcontests.exception.TournamentNotStartableException;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.DifficultyRepository;
import com.example.programmingcontests.repository.EntryUserRepository;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.TournamentNoticeTokenRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.util.TournamentNoticeMailSender;
import com.example.programmingcontests.util.UrlTokenGenerator;
import com.example.programmingcontests.viewmodel.AdminTournamentDetailViewModel;
import com.example.programmingcontests.viewmodel.QuestionViewModel;
import com.example.programmingcontests.viewmodel.TournamentQuestionViewModel;
import com.example.programmingcontests.viewmodel.TournamentViewModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TournamentService {
    private static final int NAME_MAX_LENGTH = 255;
    private static final Pattern URL_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,36}$");
    private static final ZoneId ZONE = ZoneId.of("Asia/Tokyo");
    private static final DateTimeFormatter LIST_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");
    private static final DateTimeFormatter DETAIL_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy/MM/dd(E) HH:mm", Locale.JAPANESE);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    // datetime-local の値の形（例: 2099-04-01T10:00）
    private static final DateTimeFormatter FORM_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    // 大会一覧の絞り込みの値と、状態の表示名
    private static final Map<String, String> STATUS_LABELS = Map.of(
            "draft", "下書き", "published", "公開済み", "ongoing", "開催中", "ended", "終了");

    private final TournamentRepository tournamentRepository;
    private final QuestionRepository questionRepository;
    private final DifficultyRepository difficultyRepository;
    private final UserRepository userRepository;
    private final EntryUserRepository entryUserRepository;
    private final TournamentNoticeTokenRepository tournamentNoticeTokenRepository;
    private final UrlTokenGenerator urlTokenGenerator;
    private final TournamentNoticeMailSender tournamentNoticeMailSender;
    private final String baseUrl;

    public TournamentService(TournamentRepository tournamentRepository,
                             QuestionRepository questionRepository,
                             DifficultyRepository difficultyRepository,
                             UserRepository userRepository,
                             EntryUserRepository entryUserRepository,
                             TournamentNoticeTokenRepository tournamentNoticeTokenRepository,
                             UrlTokenGenerator urlTokenGenerator,
                             TournamentNoticeMailSender tournamentNoticeMailSender,
                             @Value("${app.base-url}") String baseUrl) {
        this.tournamentRepository = tournamentRepository;
        this.questionRepository = questionRepository;
        this.difficultyRepository = difficultyRepository;
        this.userRepository = userRepository;
        this.entryUserRepository = entryUserRepository;
        this.tournamentNoticeTokenRepository = tournamentNoticeTokenRepository;
        this.urlTokenGenerator = urlTokenGenerator;
        this.tournamentNoticeMailSender = tournamentNoticeMailSender;
        this.baseUrl = baseUrl;
    }

    // 利用者が大会詳細を開く URL の、大会ごとの部分(tournaments.url)より前。例: http://localhost:8080/programmingContests/
    public String getEntryUrlPrefix() {
        return baseUrl + "/programmingContests/";
    }

    // 大会作成画面の、出題する問題のプルダウンの選択肢。承認済みで削除されていない問題を id 順に返す
    public List<QuestionViewModel> getQuestionOptions() {
        Map<Integer, String> difficultyNames = difficultyRepository.getAllDifficulties().stream()
                .collect(Collectors.toMap(Difficulty::getId, Difficulty::getName));
        List<QuestionViewModel> options = new ArrayList<>();
        for (Question question : questionRepository.getApprovedQuestions()) {
            QuestionViewModel option = new QuestionViewModel();
            option.setId(question.getId());
            option.setLabel(question.getName() + " (" + difficultyNames.get(question.getDifficulty()) + ")");
            options.add(option);
        }
        return options;
    }

    // 大会一覧(大会運営・管理者側)。削除済みを除く大会を、開始日時が新しい順に返す。
    // status は draft・published・ongoing・ended のどれか。それ以外の値(未指定も含む)なら絞り込まない
    public List<TournamentViewModel> getTournaments(String status) {
        String label = status == null ? null : STATUS_LABELS.get(status);
        List<TournamentViewModel> list = new ArrayList<>();
        for (Tournament tournament : tournamentRepository.selectAllForAdmin()) {
            if (label != null && !label.equals(statusLabel(tournament))) {
                continue;
            }
            TournamentViewModel viewModel = new TournamentViewModel();
            viewModel.setId(tournament.getId());
            viewModel.setName(tournament.getName());
            viewModel.setStartAtText(tournament.getDate().atZoneSameInstant(ZONE).format(LIST_DATE_FORMAT));
            viewModel.setTimeLimit(tournament.getTimeLimit());
            viewModel.setUrl(tournament.getUrl());
            viewModel.setStatusLabel(statusLabel(tournament));
            viewModel.setEditable(isDraft(tournament));
            list.add(viewModel);
        }
        return list;
    }

    // spec.md の決定事項2: 下書き＝未公開かつ before、公開済み＝公開かつ before、開催中＝ongoing、終了＝after
    private String statusLabel(Tournament tournament) {
        return switch (tournament.getStatus()) {
            case "ongoing" -> "開催中";
            case "after" -> "終了";
            default -> Boolean.TRUE.equals(tournament.getIsPublished()) ? "公開済み" : "下書き";
        };
    }

    private boolean isDraft(Tournament tournament) {
        return "before".equals(tournament.getStatus()) && !Boolean.TRUE.equals(tournament.getIsPublished());
    }

    private boolean isPublishedBeforeStart(Tournament tournament) {
        return "before".equals(tournament.getStatus()) && Boolean.TRUE.equals(tournament.getIsPublished());
    }

    // 大会詳細(大会運営・管理者側)。どの状態の大会でも返す。大会がなければ TournamentNotFoundException
    public AdminTournamentDetailViewModel getAdminDetail(int id) {
        Tournament tournament = tournamentRepository.selectTournamentById(id);
        if (tournament == null) {
            throw new TournamentNotFoundException("大会が見つかりません");
        }
        OffsetDateTime now = OffsetDateTime.now(ZONE);
        ZonedDateTime start = tournament.getDate().atZoneSameInstant(ZONE);
        ZonedDateTime end = start.plusMinutes(tournament.getTimeLimit());

        AdminTournamentDetailViewModel detail = new AdminTournamentDetailViewModel();
        detail.setId(tournament.getId());
        detail.setName(tournament.getName());
        detail.setStatusLabel(statusLabel(tournament));
        // 日をまたいで終わるときは、終わりにも日付を付ける
        detail.setPeriodText(start.format(DETAIL_DATE_FORMAT) + "～" + end.format(
                start.toLocalDate().equals(end.toLocalDate()) ? TIME_FORMAT : DETAIL_DATE_FORMAT));
        detail.setTimeLimit(tournament.getTimeLimit());
        detail.setDescription(tournament.getDescription());
        detail.setUrl(tournament.getUrl());
        detail.setEntryUrl(getEntryUrlPrefix() + tournament.getUrl());
        detail.setQuestions(questionViewModels(id));
        detail.setStopText(stopText(tournament.getStopRemainingTime(), end));
        detail.setParticipantCount(entryUserRepository.countParticipants(id));
        detail.setStartable(isPublishedBeforeStart(tournament) && !tournament.getDate().isAfter(now));
        detail.setRemainingText("ongoing".equals(tournament.getStatus()) ? remainingText(now, end) : null);
        return detail;
    }

    private List<TournamentQuestionViewModel> questionViewModels(int tournamentId) {
        List<TournamentQuestionViewModel> questions = new ArrayList<>();
        for (TournamentQuestionDto dto : tournamentRepository.findTournamentQuestions(tournamentId)) {
            questions.add(HistoryService.toViewModel(questions.size() + 1, dto));
        }
        return questions;
    }

    private String stopText(Integer stopRemainingTime, ZonedDateTime end) {
        if (stopRemainingTime == null) {
            return "しない";
        }
        return "する(終了の" + stopRemainingTime + "分前 "
                + end.minusMinutes(stopRemainingTime).format(TIME_FORMAT) + " から)";
    }

    // 1分に満たない端数は切り上げる。終了の時刻を過ぎていても、自動で終了になるまでは開催中のままになる
    private String remainingText(OffsetDateTime now, ZonedDateTime end) {
        long seconds = Duration.between(now, end).toSeconds();
        return seconds <= 0 ? "まもなく終了します" : "残り約" + (seconds + 59) / 60 + "分";
    }

    // 入力チェックのあと、大会を下書きとして登録し、出題する問題を上から順に 1, 2, 3… の番号で登録する
    @Transactional
    public void createTournament(TournamentForm form) {
        Tournament tournament = validateTournament(form, null);
        List<Integer> questionIds = validateQuestionIds(form.getQuestionIds());

        tournament.setUrl(isNotEntered(form.getUrl()) ? generateUnusedUrl() : form.getUrl());
        try {
            tournamentRepository.insertTournament(tournament);
        } catch (DuplicateKeyException e) {
            // 確認のあとに、同時に同じ URL が登録された場合
            throw new DuplicateTournamentUrlException(
                    "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります");
        }
        insertQuestionList(tournament.getId(), questionIds);
    }

    // 編集画面に出す、今の値を詰めたフォーム。下書きでなければ編集させない
    public TournamentForm getEditForm(int id) {
        Tournament tournament = getEditableTournament(id);
        TournamentForm form = new TournamentForm();
        form.setName(tournament.getName());
        form.setDate(tournament.getDate().atZoneSameInstant(ZONE).format(FORM_DATE_FORMAT));
        form.setTimeLimit(String.valueOf(tournament.getTimeLimit()));
        form.setDescription(tournament.getDescription());
        form.setUrl(tournament.getUrl());
        form.setStopRemainingTime(tournament.getStopRemainingTime() == null
                ? null : String.valueOf(tournament.getStopRemainingTime()));
        form.setQuestionIds(tournamentRepository.selectQuestionIdsByTournamentId(id).stream()
                .map(String::valueOf)
                .collect(Collectors.toCollection(ArrayList::new)));
        return form;
    }

    // 下書きの大会を、作成と同じ入力チェックのあとで更新し、出題する問題を消して 1, 2, 3… の番号で入れ直す
    @Transactional
    public void updateTournament(int id, TournamentForm form) {
        Tournament current = getEditableTournament(id);
        Tournament tournament = validateTournament(form, current.getUrl());
        List<Integer> questionIds = validateQuestionIds(form.getQuestionIds());

        tournament.setId(id);
        tournament.setUrl(isNotEntered(form.getUrl()) ? generateUnusedUrl() : form.getUrl());
        int updated;
        try {
            updated = tournamentRepository.updateDraftTournament(tournament);
        } catch (DuplicateKeyException e) {
            // 確認のあとに、同時に同じ URL が登録された場合
            throw new DuplicateTournamentUrlException(
                    "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります");
        }
        if (updated == 0) {
            // 取得のあとに、公開・削除された場合
            throw new TournamentNotEditableException("編集できるのは下書きの大会だけです");
        }
        tournamentRepository.deleteQuestionList(id);
        insertQuestionList(id, questionIds);
    }

    // 下書きの大会を、開始日時と出題する問題を確かめてから公開し、利用者にメールで知らせる。
    // 確認から更新まで大会の行をロックする
    @Transactional
    public void publishTournament(int id) {
        Tournament tournament = tournamentRepository.selectTournamentByIdForUpdate(id);
        if (tournament == null) {
            throw new TournamentNotFoundException("大会が見つかりません");
        }
        if (!isDraft(tournament)) {
            throw new TournamentNotPublishableException("公開できるのは下書きの大会だけです");
        }
        if (!tournament.getDate().isAfter(OffsetDateTime.now(ZONE))) {
            throw new TournamentNotPublishableException(
                    "開始日時を過ぎた大会は公開できません。開始日時を変えてから公開してください");
        }
        if (tournamentRepository.selectQuestionIdsByTournamentId(id).isEmpty()) {
            throw new TournamentNotPublishableException("出題する問題がない大会は公開できません");
        }
        if (tournamentRepository.existsUnusableQuestion(id)) {
            throw new TournamentNotPublishableException("出題する問題に、承認されていないか削除された問題があります");
        }
        if (tournamentRepository.publishDraftTournament(id) == 0) {
            // ロックしているので通常は起きないが、確認のあとに公開・削除された場合
            throw new TournamentNotPublishableException("公開できるのは下書きの大会だけです");
        }
        notifyUsers(tournament);
    }

    // 利用者ごとに認証 URL のトークンを作って保存し、コミットの後にメールで送る
    private void notifyUsers(Tournament tournament) {
        Map<String, String> tokensByMail = new LinkedHashMap<>();
        for (User user : userRepository.getGeneralUsers()) {
            String rawToken = urlTokenGenerator.generate();
            TournamentNoticeToken token = new TournamentNoticeToken();
            token.setUserId(user.getId());
            token.setTournamentId(tournament.getId());
            token.setTokenHash(urlTokenGenerator.hash(rawToken));
            tournamentNoticeTokenRepository.insertToken(token);
            tokensByMail.put(user.getMail(), rawToken);
        }
        tournamentNoticeMailSender.sendAfterCommit(tournament, tokensByMail);
    }

    // 公開済みで開催前の大会を、開始日時を過ぎていれば開始する。確認から更新まで大会の行をロックする
    // 制限時間を開始した時刻から数えるため、開始日時(date)は開始した時刻に書き換わる
    @Transactional
    public void startTournament(int id) {
        Tournament tournament = tournamentRepository.selectTournamentByIdForUpdate(id);
        if (tournament == null) {
            throw new TournamentNotFoundException("大会が見つかりません");
        }
        if (!isPublishedBeforeStart(tournament)) {
            throw new TournamentNotStartableException("開始できるのは公開済みで開催前の大会だけです");
        }
        if (tournament.getDate().isAfter(OffsetDateTime.now(ZONE))) {
            throw new TournamentNotStartableException("開始日時より前には開始できません");
        }
        if (tournamentRepository.startPublishedTournament(id) == 0) {
            // ロックしているので通常は起きないが、確認のあとに開始・削除された場合
            throw new TournamentNotStartableException("開始できるのは公開済みで開催前の大会だけです");
        }
    }

    // 制限時間を過ぎた開催中の大会を終了にする。画面からは呼ばず、決まった間隔で自動で実行する
    @Scheduled(cron = "${tournament.finish-cron}")
    public void finishExpiredTournaments() {
        tournamentRepository.finishExpiredTournaments();
    }

    // 大会がなければ TournamentNotFoundException、下書きでなければ TournamentNotEditableException
    private Tournament getEditableTournament(int id) {
        Tournament tournament = tournamentRepository.selectTournamentById(id);
        if (tournament == null) {
            throw new TournamentNotFoundException("大会が見つかりません");
        }
        if (!isDraft(tournament)) {
            throw new TournamentNotEditableException("編集できるのは下書きの大会だけです");
        }
        return tournament;
    }

    // tournamentId は、出題する問題があるときだけ使う
    private void insertQuestionList(Integer tournamentId, List<Integer> questionIds) {
        for (int i = 0; i < questionIds.size(); i++) {
            tournamentRepository.insertQuestionList(tournamentId, questionIds.get(i), i + 1);
        }
    }

    // 振った UUID がすでに使われていたら振り直す
    private String generateUnusedUrl() {
        String url;
        do {
            url = UUID.randomUUID().toString();
        } while (tournamentRepository.existsTournamentByUrl(url));
        return url;
    }

    // 最初に見つけた誤りで例外を投げ、問題なければ URL 以外を詰めた大会を返す。
    // currentUrl は編集中の大会の今の URL（作成なら null）で、同じ URL は重複として扱わない
    private Tournament validateTournament(TournamentForm form, String currentUrl) {
        validateName(form.getName());
        OffsetDateTime date = parseDate(form.getDate());
        int timeLimit = parseTimeLimit(form.getTimeLimit());
        validateDescription(form.getDescription());
        validateUrl(form.getUrl(), currentUrl);
        Integer stopRemainingTime = parseStopRemainingTime(form.getStopRemainingTime(), timeLimit);

        Tournament tournament = new Tournament();
        tournament.setName(form.getName());
        tournament.setDate(date);
        tournament.setDescription(form.getDescription());
        tournament.setTimeLimit(timeLimit);
        tournament.setStopRemainingTime(stopRemainingTime);
        return tournament;
    }

    private void validateName(String name) {
        if (isNotEntered(name)) {
            throw new InvalidTournamentInputException("大会名を入力してください");
        }
        if (length(name) > NAME_MAX_LENGTH) {
            throw new InvalidTournamentInputException("大会名は255文字以内で入力してください");
        }
    }

    // 必須、形式、現在より後かを確認し、開始日時を返す
    private OffsetDateTime parseDate(String date) {
        if (isNotEntered(date)) {
            throw new InvalidTournamentInputException("開始日時を入力してください");
        }
        OffsetDateTime parsed;
        try {
            parsed = LocalDateTime.parse(date).atZone(ZONE).toOffsetDateTime();
        } catch (DateTimeParseException e) {
            throw new InvalidTournamentInputException("開始日時の形式が正しくありません");
        }
        if (!parsed.isAfter(OffsetDateTime.now(ZONE))) {
            throw new InvalidTournamentInputException("開始日時は現在より後にしてください");
        }
        return parsed;
    }

    // 必須、整数か、1分以上かを確認し、制限時間を返す
    private int parseTimeLimit(String value) {
        if (isNotEntered(value)) {
            throw new InvalidTournamentInputException("制限時間を入力してください");
        }
        int timeLimit;
        try {
            timeLimit = Integer.parseInt(value.strip());
        } catch (NumberFormatException e) {
            throw new InvalidTournamentInputException("制限時間の形式が正しくありません");
        }
        if (timeLimit < 1) {
            throw new InvalidTournamentInputException("制限時間は1分以上にしてください");
        }
        return timeLimit;
    }

    private void validateDescription(String description) {
        if (isNotEntered(description)) {
            throw new InvalidTournamentInputException("概要を入力してください");
        }
    }

    private void validateUrl(String url, String currentUrl) {
        // 未入力のときは UUID を付けるので、チェックしない
        if (isNotEntered(url)) {
            return;
        }
        if (!URL_PATTERN.matcher(url).matches()) {
            throw new InvalidTournamentInputException("URLは英数字・ハイフン・アンダースコアの36文字以内で入力してください");
        }
        // 編集中の大会自身の URL のままなら、重複ではない
        if (url.equals(currentUrl)) {
            return;
        }
        if (tournamentRepository.existsTournamentByUrl(url)) {
            throw new DuplicateTournamentUrlException(
                    "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります");
        }
    }

    // 任意の項目。入力があるときだけ、整数か、1分以上かつ制限時間より短いかを確認する。未入力なら null を返す
    private Integer parseStopRemainingTime(String value, int timeLimit) {
        if (isNotEntered(value)) {
            return null;
        }
        int stopRemainingTime;
        try {
            stopRemainingTime = Integer.parseInt(value.strip());
        } catch (NumberFormatException e) {
            throw new InvalidTournamentInputException("更新停止の形式が正しくありません");
        }
        if (stopRemainingTime < 1) {
            throw new InvalidTournamentInputException("更新停止は1分以上にしてください");
        }
        if (stopRemainingTime >= timeLimit) {
            throw new InvalidTournamentInputException("更新停止は制限時間より短くしてください");
        }
        return stopRemainingTime;
    }

    // 空の行がないか、どれも承認済みで削除されていない問題か、重複がないかを確認し、id を順番どおりに返す。0問は許す
    private List<Integer> validateQuestionIds(List<String> questionIds) {
        if (questionIds.isEmpty()) {
            return List.of();
        }
        for (String questionId : questionIds) {
            if (isNotEntered(questionId)) {
                throw new InvalidTournamentInputException("出題する問題を選んでください");
            }
        }
        Set<Integer> approvedIds = questionRepository.getApprovedQuestions().stream()
                .map(Question::getId)
                .collect(Collectors.toSet());
        List<Integer> ids = new ArrayList<>();
        for (String questionId : questionIds) {
            int id;
            try {
                id = Integer.parseInt(questionId);
            } catch (NumberFormatException e) {
                throw new InvalidTournamentInputException("出題できない問題が選ばれています");
            }
            if (!approvedIds.contains(id)) {
                throw new InvalidTournamentInputException("出題できない問題が選ばれています");
            }
            ids.add(id);
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new InvalidTournamentInputException("同じ問題が2回以上選ばれています");
        }
        return ids;
    }

    // 入力されていない（null か空白だけ）か
    private boolean isNotEntered(String value) {
        return value == null || value.isBlank();
    }

    // PostgreSQL の char_length に合わせ、コードポイントで数える
    private int length(String value) {
        return value.codePointCount(0, value.length());
    }
}
