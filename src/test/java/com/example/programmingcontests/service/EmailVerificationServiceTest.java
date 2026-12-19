package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.entity.TournamentNoticeToken;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidEmailVerificationTokenException;
import com.example.programmingcontests.repository.TournamentNoticeTokenRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.util.UrlTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class EmailVerificationServiceTest {
    private TournamentNoticeTokenRepository tokenRepository;
    private TournamentRepository tournamentRepository;
    private UserRepository userRepository;
    private UrlTokenGenerator urlTokenGenerator;
    private EmailService emailService;
    private EmailVerificationService emailVerificationService;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(TournamentNoticeTokenRepository.class);
        tournamentRepository = mock(TournamentRepository.class);
        userRepository = mock(UserRepository.class);
        urlTokenGenerator = mock(UrlTokenGenerator.class);
        emailService = mock(EmailService.class);
        when(urlTokenGenerator.generate()).thenReturn("raw");
        when(urlTokenGenerator.hash("raw")).thenReturn("hashed");
        emailVerificationService = new EmailVerificationService(
                tokenRepository, tournamentRepository, userRepository, urlTokenGenerator, emailService);
        // @Value で入る項目は、単体テストでは自分で入れる
        ReflectionTestUtils.setField(emailVerificationService, "baseUrl", "http://localhost:8080");
    }

    // ---- verify（メールのURLを開いたとき） ----

    @Test
    void 認証日時を更新して大会のURLを返す() {
        VerificationTargetDto target = new VerificationTargetDto();
        target.setUserId(3);
        target.setTournamentUrl("spring");
        when(tokenRepository.getVerificationTarget("hashed")).thenReturn(target);

        assertEquals("spring", emailVerificationService.verify("raw"));
        verify(userRepository).markMailVerified(3);
    }

    @Test
    void 使えないトークンや空のトークンなら更新しない() {
        for (String token : new String[]{"raw", null, "", " "}) {
            InvalidEmailVerificationTokenException e = assertThrows(InvalidEmailVerificationTokenException.class,
                    () -> emailVerificationService.verify(token));
            assertEquals("URL が正しくないか、有効期限が切れています", e.getMessage());
        }
        verify(userRepository, never()).markMailVerified(anyInt());
    }

    // ---- sendEntryVerificationMail（エントリー時の認証メール） ----

    private LoginUserDetails loginUser() {
        User user = new User();
        user.setId(3);
        user.setMail("user@morijyobi.ac.jp");
        return new LoginUserDetails(user);
    }

    private Tournament tournament(String status, OffsetDateTime date) {
        Tournament tournament = new Tournament();
        tournament.setId(7);
        tournament.setStatus(status);
        tournament.setDate(date);
        return tournament;
    }

    @Test
    void 開催前の大会なら古いトークンを消して新しく作りメールを送る() {
        when(tournamentRepository.selectPublishedTournamentByUrl("spring"))
                .thenReturn(tournament("before", OffsetDateTime.now().plusDays(1)));
        when(tokenRepository.existsRecentToken(3, 7)).thenReturn(false);

        assertTrue(emailVerificationService.sendEntryVerificationMail(loginUser(), "spring"));

        verify(tokenRepository).deleteToken(3, 7);
        ArgumentCaptor<TournamentNoticeToken> captor = ArgumentCaptor.forClass(TournamentNoticeToken.class);
        verify(tokenRepository).insertToken(captor.capture());
        assertEquals(3, captor.getValue().getUserId());
        assertEquals(7, captor.getValue().getTournamentId());
        assertEquals("hashed", captor.getValue().getTokenHash()); // DB にはハッシュだけを保存する
        verify(emailService).sendEntryVerificationMail("user@morijyobi.ac.jp",
                "http://localhost:8080/email-verification?token=raw");
    }

    @Test
    void 直近に送っているときは送らない() {
        when(tournamentRepository.selectPublishedTournamentByUrl("spring"))
                .thenReturn(tournament("before", OffsetDateTime.now().plusDays(1)));
        when(tokenRepository.existsRecentToken(3, 7)).thenReturn(true);

        assertFalse(emailVerificationService.sendEntryVerificationMail(loginUser(), "spring"));
        verify(emailService, never()).sendEntryVerificationMail(anyString(), anyString());
        verify(tokenRepository, never()).insertToken(any());
    }

    @Test
    void 見つからない大会や開催前でない大会には送らない() {
        // 存在しない・非公開の大会
        when(tournamentRepository.selectPublishedTournamentByUrl("none")).thenReturn(null);
        assertFalse(emailVerificationService.sendEntryVerificationMail(loginUser(), "none"));

        // 開催中の大会
        when(tournamentRepository.selectPublishedTournamentByUrl("ongoing"))
                .thenReturn(tournament("ongoing", OffsetDateTime.now().minusMinutes(10)));
        assertFalse(emailVerificationService.sendEntryVerificationMail(loginUser(), "ongoing"));

        // 状態は before だが、開始時刻を過ぎている大会
        when(tournamentRepository.selectPublishedTournamentByUrl("late"))
                .thenReturn(tournament("before", OffsetDateTime.now().minusMinutes(1)));
        assertFalse(emailVerificationService.sendEntryVerificationMail(loginUser(), "late"));

        verify(emailService, never()).sendEntryVerificationMail(anyString(), anyString());
        verify(tokenRepository, never()).insertToken(any());
    }
}