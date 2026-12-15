package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.exception.InvalidEmailVerificationTokenException;
import com.example.programmingcontests.repository.TournamentNoticeTokenRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.util.UrlTokenGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 大会の通知メールの URL を開いたときの、メール認証。 */
@Service
public class EmailVerificationService {
    private final TournamentNoticeTokenRepository tournamentNoticeTokenRepository;
    private final UserRepository userRepository;
    private final UrlTokenGenerator urlTokenGenerator;

    public EmailVerificationService(TournamentNoticeTokenRepository tournamentNoticeTokenRepository,
                                    UserRepository userRepository,
                                    UrlTokenGenerator urlTokenGenerator) {
        this.tournamentNoticeTokenRepository = tournamentNoticeTokenRepository;
        this.userRepository = userRepository;
        this.urlTokenGenerator = urlTokenGenerator;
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
        userRepository.updateAuthenticatedAt(target.getUserId());
        return target.getTournamentUrl();
    }
}
