package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.DifficultyRepository;
import com.example.programmingcontests.repository.QuestionRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.QuestionViewModel;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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

    private final TournamentRepository tournamentRepository;
    private final QuestionRepository questionRepository;
    private final DifficultyRepository difficultyRepository;

    public TournamentService(TournamentRepository tournamentRepository,
                             QuestionRepository questionRepository,
                             DifficultyRepository difficultyRepository) {
        this.tournamentRepository = tournamentRepository;
        this.questionRepository = questionRepository;
        this.difficultyRepository = difficultyRepository;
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

    // 入力チェックのあと、大会を下書きとして登録し、出題する問題を上から順に 1, 2, 3… の番号で登録する
    @Transactional
    public void createTournament(TournamentForm form) {
        Tournament tournament = validateTournament(form);
        List<Integer> questionIds = validateQuestionIds(form.getQuestionIds());

        tournament.setUrl(isNotEntered(form.getUrl()) ? generateUnusedUrl() : form.getUrl());
        try {
            tournamentRepository.insertTournament(tournament);
        } catch (DuplicateKeyException e) {
            // 確認のあとに、同時に同じ URL が登録された場合
            throw new DuplicateTournamentUrlException(
                    "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります");
        }
        for (int i = 0; i < questionIds.size(); i++) {
            tournamentRepository.insertQuestionList(tournament.getId(), questionIds.get(i), i + 1);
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

    // 最初に見つけた誤りで例外を投げ、問題なければ URL 以外を詰めた大会を返す
    private Tournament validateTournament(TournamentForm form) {
        validateName(form.getName());
        OffsetDateTime date = parseDate(form.getDate());
        int timeLimit = parseTimeLimit(form.getTimeLimit());
        validateDescription(form.getDescription());
        validateUrl(form.getUrl());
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

    private void validateUrl(String url) {
        // 未入力のときは UUID を付けるので、チェックしない
        if (isNotEntered(url)) {
            return;
        }
        if (!URL_PATTERN.matcher(url).matches()) {
            throw new InvalidTournamentInputException("URLは英数字・ハイフン・アンダースコアの36文字以内で入力してください");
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
