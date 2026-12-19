package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import com.example.programmingcontests.exception.InvalidEmailVerificationTokenException;
import com.example.programmingcontests.repository.TournamentNoticeTokenRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.util.UrlTokenGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/** 大会の通知メールの URL を開いたときの、メール認証。 */
@Service
public class EmailVerificationService {
    private final TournamentNoticeTokenRepository tournamentNoticeTokenRepository;
    private final TournamentRepository tournamentRepository;
    private final UserRepository userRepository;
    private final UrlTokenGenerator urlTokenGenerator;
    private final EmailService emailService;
    @Value("${app.base-url}")
    private String baseUrl;


    public EmailVerificationService(TournamentNoticeTokenRepository tournamentNoticeTokenRepository, TournamentRepository tournamentRepository,
                                    UserRepository userRepository,
                                    UrlTokenGenerator urlTokenGenerator, EmailService emailService) {
        this.tournamentNoticeTokenRepository = tournamentNoticeTokenRepository;
        this.tournamentRepository = tournamentRepository;
        this.userRepository = userRepository;
        this.urlTokenGenerator = urlTokenGenerator;
        this.emailService = emailService;
    }

    // トークンが指す利用者の認証日時を今にして、大会に付随する URL を返す。大会が始まるまでは何度でも使える
    @Transactional
    public String verify(String token) {
        VerificationTargetDto target = token == null || token.isBlank()
                ? null
                : tournamentNoticeTokenRepository.getVerificationTarget(urlTokenGenerator.hash(token));
        if (target == null) {
            throw new InvalidEmailVerificationTokenException("URL が正しくないか、有効期限が切れています");
        }
        userRepository.markMailVerified(target.getUserId());
        return target.getTournamentUrl();
    }

    /**
     * ログイン中の利用者の登録アドレスに、この大会向けの認証メールを送る。
     * 公開済みで開催前の大会でないとき、または直近1分以内に送っているときは、送らずに false を返す。
     */
    @Transactional
    public boolean sendEntryVerificationMail(LoginUserDetails loginUser, String tournamentUrl) {
        Tournament tournament = tournamentRepository.selectPublishedTournamentByUrl(tournamentUrl);
        if (tournament == null
                || !"before".equals(tournament.getStatus())
                || !tournament.getDate().isAfter(OffsetDateTime.now())) {
            return false;
        }
        int userId = loginUser.getId();
        if (tournamentNoticeTokenRepository.existsRecentToken(userId, tournament.getId())) {
            return false;
        }

        String rawToken = urlTokenGenerator.generate();
        TournamentNoticeToken token = new TournamentNoticeToken();
        token.setUserId(userId);
        token.setTournamentId(tournament.getId());
        token.setTokenHash(urlTokenGenerator.hash(rawToken));

        tournamentNoticeTokenRepository.deleteToken(userId, tournament.getId());
        tournamentNoticeTokenRepository.insertToken(token);

        emailService.sendEntryVerificationMail(loginUser.getMail(),
                baseUrl + "/email-verification?token=" + rawToken);
        return true;
    }
}
