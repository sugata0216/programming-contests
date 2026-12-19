package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.EmailVerificationToken;
import com.example.programmingcontests.exception.InvalidSignupTokenException;
import com.example.programmingcontests.exception.InvalidSignupEmailException;
import com.example.programmingcontests.exception.InvalidSignupInputException;
import com.example.programmingcontests.repository.EmailVerificationTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SignupService {
    private static final String ALLOWED_EMAIL_DOMAIN = "morijyobi.ac.jp";

    private final EmailVerificationTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final UserAccountService userAccountService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.base-url}")
    private String baseUrl;
    @Value("${app.signup-token-ttl-minutes:30}")
    private long tokenTtlMinutes;

    public SignupService(EmailVerificationTokenRepository tokenRepository,
                         EmailService emailService,
                         PasswordEncoder passwordEncoder,
                         UserAccountService userAccountService) {
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.userAccountService = userAccountService;
    }

    @Transactional
    public void sendVerificationMail(String email) {
        String normalizedEmail = normalizeAndValidateEmail(email);
        // 既存アカウントの有無で応答を変えないようにする。
        if (userAccountService.emailExists(normalizedEmail)) return;

        String rawToken = issueToken(normalizedEmail);
        String link = baseUrl + "/signup/complete?token=" + rawToken;
        emailService.sendVerificationMail(normalizedEmail, link);
    }

    /** 認証用のトークンを作って保存し、メールのリンクに入れる元の文字列を返す。同じアドレスの古いトークンは消す */
    @Transactional
    public String issueToken(String normalizedEmail) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        tokenRepository.deleteByEmail(normalizedEmail);
        EmailVerificationToken token = new EmailVerificationToken();
        token.setEmail(normalizedEmail);
        token.setTokenHash(sha256(rawToken));
        token.setExpiresAt(OffsetDateTime.now().plus(tokenTtlMinutes, ChronoUnit.MINUTES));
        token.setCreatedAt(OffsetDateTime.now());
        tokenRepository.insert(token);
        return rawToken;
    }

    private String normalizeAndValidateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidSignupEmailException("メールアドレスを入力してください。");
        }
        String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalizedEmail.length() > 255) {
            throw new InvalidSignupEmailException("メールアドレスは255文字以内で入力してください。");
        }
        if (!EmailValidator.getInstance().isValid(normalizedEmail)) {
            throw new InvalidSignupEmailException("メールアドレスの形式で入力してください。");
        }
        int atIndex = normalizedEmail.lastIndexOf('@');
        String domain = atIndex >= 0 ? normalizedEmail.substring(atIndex + 1) : "";
        if (!ALLOWED_EMAIL_DOMAIN.equals(domain)) {
            throw new InvalidSignupEmailException(
                    "@morijyobi.ac.jp のメールアドレスを入力してください。");
        }
        return normalizedEmail;
    }

    public String getEmailForUsableToken(String rawToken) {
        EmailVerificationToken token = findUsableToken(rawToken);
        return token.getEmail();
    }

    @Transactional
    public void completeSignup(String rawToken, String username, String rawPassword) {
        validateSignupInput(username, rawPassword);
        EmailVerificationToken token = tokenRepository.findUsableByHashForUpdate(
                sha256(requireToken(rawToken)), OffsetDateTime.now());
        if (token == null) throw invalidTokenException();

        // このメソッドは既存 users Entity/Repository に合わせて実装する。
        userAccountService.createUser(token.getEmail(), username.trim(),
                passwordEncoder.encode(rawPassword));
        if (tokenRepository.markUsed(token.getId(), OffsetDateTime.now()) != 1) {
            throw new InvalidSignupTokenException("この認証リンクはすでに使用されています。メールアドレス登録画面からやり直してください。");
        }
    }

    private void validateSignupInput(String username, String rawPassword) {
        if (username == null || username.isBlank()) {
            throw new InvalidSignupInputException("名前を入力してください。");
        }
        String normalizedName = username.trim();
        if (normalizedName.codePointCount(0, normalizedName.length()) > 20) {
            throw new InvalidSignupInputException("名前は20文字以内で入力してください。");
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new InvalidSignupInputException("パスワードを入力してください。");
        }
        if (!rawPassword.matches("[A-Za-z0-9]{8,72}")) {
            throw new InvalidSignupInputException("パスワードは半角英数字8〜72文字で入力してください。");
        }
    }

    private EmailVerificationToken findUsableToken(String rawToken) {
        EmailVerificationToken token = tokenRepository.findUsableByHash(
                sha256(requireToken(rawToken)), OffsetDateTime.now());
        if (token == null) throw invalidTokenException();
        return token;
    }

    private String requireToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw invalidTokenException();
        return rawToken;
    }

    private InvalidSignupTokenException invalidTokenException() {
        return new InvalidSignupTokenException(
                "認証リンクが無効か、有効期限が切れています。メールアドレス登録画面からやり直してください。");
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}