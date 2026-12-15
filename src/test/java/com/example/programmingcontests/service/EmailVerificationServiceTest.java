package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.VerificationTargetDto;
import com.example.programmingcontests.exception.InvalidEmailVerificationTokenException;
import com.example.programmingcontests.repository.TournamentNoticeTokenRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.util.UrlTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class EmailVerificationServiceTest {
    private TournamentNoticeTokenRepository tokenRepository;
    private UserRepository userRepository;
    private EmailVerificationService emailVerificationService;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(TournamentNoticeTokenRepository.class);
        userRepository = mock(UserRepository.class);
        UrlTokenGenerator urlTokenGenerator = mock(UrlTokenGenerator.class);
        when(urlTokenGenerator.hash("raw")).thenReturn("hashed");
        emailVerificationService = new EmailVerificationService(tokenRepository, userRepository, urlTokenGenerator);
    }

    @Test
    void 認証日時を更新して大会のURLを返す() {
        VerificationTargetDto target = new VerificationTargetDto();
        target.setUserId(3);
        target.setTournamentUrl("spring");
        when(tokenRepository.getVerificationTarget("hashed")).thenReturn(target);

        assertEquals("spring", emailVerificationService.verify("raw"));
        verify(userRepository).updateAuthenticatedAt(3);
    }

    @Test
    void 使えないトークンや空のトークンなら更新しない() {
        for (String token : new String[]{"raw", null, "", " "}) {
            InvalidEmailVerificationTokenException e = assertThrows(InvalidEmailVerificationTokenException.class,
                    () -> emailVerificationService.verify(token));
            assertEquals("URL が正しくないか、有効期限が切れています", e.getMessage());
        }
        verify(userRepository, never()).updateAuthenticatedAt(anyInt());
    }
}
