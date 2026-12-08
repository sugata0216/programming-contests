package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.TournamentRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TournamentService {
    private static final int NAME_MAX_LENGTH = 255;
    private static final Pattern URL_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,36}$");
    private static final ZoneId ZONE = ZoneId.of("Asia/Tokyo");

    private final TournamentRepository tournamentRepository;

    public TournamentService(TournamentRepository tournamentRepository) {
        this.tournamentRepository = tournamentRepository;
    }

    // 入力チェックのあと、大会を下書きとして登録する
    @Transactional
    public void createTournament(TournamentForm form) {
        OffsetDateTime date = validateTournament(form);

        Tournament tournament = new Tournament();
        tournament.setName(form.getName());
        tournament.setDate(date);
        tournament.setDescription(form.getDescription());
        tournament.setTimeLimit(form.getTimeLimit());
        tournament.setStopRemainingTime(form.getStopRemainingTime());
        tournament.setUrl(isNotEntered(form.getUrl()) ? generateUnusedUrl() : form.getUrl());
        try {
            tournamentRepository.insertTournament(tournament);
        } catch (DuplicateKeyException e) {
            // 確認のあとに、同時に同じ URL が登録された場合
            throw new DuplicateTournamentUrlException(
                    "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります");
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

    // 最初に見つけた誤りで例外を投げ、問題なければ開始日時を返す
    private OffsetDateTime validateTournament(TournamentForm form) {
        validateName(form.getName());
        OffsetDateTime date = parseDate(form.getDate());
        validateTimeLimit(form.getTimeLimit());
        validateDescription(form.getDescription());
        validateUrl(form.getUrl());
        validateStopRemainingTime(form.getStopRemainingTime(), form.getTimeLimit());
        return date;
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

    private void validateTimeLimit(Integer timeLimit) {
        if (timeLimit == null) {
            throw new InvalidTournamentInputException("制限時間を入力してください");
        }
        if (timeLimit < 1) {
            throw new InvalidTournamentInputException("制限時間は1分以上にしてください");
        }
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

    // 任意の項目。入力があるときだけ、1分以上かつ制限時間より短いかを確認する
    private void validateStopRemainingTime(Integer stopRemainingTime, int timeLimit) {
        if (stopRemainingTime == null) {
            return;
        }
        if (stopRemainingTime < 1) {
            throw new InvalidTournamentInputException("更新停止は1分以上にしてください");
        }
        if (stopRemainingTime >= timeLimit) {
            throw new InvalidTournamentInputException("更新停止は制限時間より短くしてください");
        }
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
