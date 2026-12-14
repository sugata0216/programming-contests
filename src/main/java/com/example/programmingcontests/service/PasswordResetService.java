package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.ResetToken;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidPasswordResetInputException;
import com.example.programmingcontests.exception.InvalidPasswordResetRequestInputException;
import com.example.programmingcontests.exception.InvalidPasswordResetTokenException;
import com.example.programmingcontests.form.PasswordResetForm;
import com.example.programmingcontests.form.PasswordResetRequestForm;
import com.example.programmingcontests.repository.ResetTokenRepository;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.util.PasswordResetMailSender;
import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetService {
    // 再設定の URL の有効期限（要件で発行から1時間と決まっている）
    private static final long TOKEN_TTL_MINUTES = 60;
    private static final String ALLOWED_EMAIL_DOMAIN = "morijyobi.ac.jp";

    private final UserRepository userRepository;
    private final ResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetMailSender passwordResetMailSender;
    private final String baseUrl;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(UserRepository userRepository,
                                ResetTokenRepository resetTokenRepository,
                                PasswordEncoder passwordEncoder,
                                PasswordResetMailSender passwordResetMailSender,
                                @Value("${app.base-url}") String baseUrl) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetMailSender = passwordResetMailSender;
        this.baseUrl = baseUrl;
    }

    // 再設定の URL を発行し、コミットの後にメールで送る。
    // どのアドレスが登録されているかを調べられないように、登録されていないアドレスでも成功と同じに終える
    @Transactional
    public void requestReset(PasswordResetRequestForm form) {
        String email = normalizeAndValidateEmail(form.getEmail());
        User user = userRepository.getUserByMail(email);
        if (user == null) {
            return;
        }

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        // 最後に申請した URL だけを使えるように、古いトークンを消してから保存する
        resetTokenRepository.deleteResetTokensByUserId(user.getId());
        ResetToken token = new ResetToken();
        token.setToken(sha256(rawToken));
        token.setUserId(user.getId());
        token.setExpiredDate(OffsetDateTime.now().plusMinutes(TOKEN_TTL_MINUTES));
        resetTokenRepository.insertResetToken(token);

        passwordResetMailSender.sendAfterCommit(user.getMail(), baseUrl + "/password/reset/new?token=" + rawToken);
    }

    // 再設定の画面を開く前に、URL のトークンが使えるかを確かめる
    public void checkToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank() || resetTokenRepository.getUsableResetToken(sha256(rawToken)) == null) {
            throw invalidTokenException();
        }
    }

    // 新しいパスワードを設定し、そのユーザーのトークンをすべて消す
    @Transactional
    public void resetPassword(PasswordResetForm form) {
        String rawToken = form.getToken();
        // 同じ URL で同時に送られても1回だけ通すように、トークンの行をロックしてから調べる
        ResetToken token = rawToken == null || rawToken.isBlank()
                ? null
                : resetTokenRepository.getUsableResetTokenForUpdate(sha256(rawToken));
        if (token == null) {
            throw invalidTokenException();
        }

        String newPassword = form.getNewPassword();
        String newPasswordConfirm = form.getNewPasswordConfirm();
        if (newPassword == null || newPassword.isBlank()
                || newPasswordConfirm == null || newPasswordConfirm.isBlank()) {
            throw new InvalidPasswordResetInputException("すべての項目を入力してください。", rawToken);
        }
        // bcrypt が扱えるのは72バイトまでなので、新規登録・パスワード変更と同じく72文字を上限にする
        if (!newPassword.matches("[A-Za-z0-9]{8,72}")) {
            throw new InvalidPasswordResetInputException("新しいパスワードは半角英数字8〜72文字で入力してください。", rawToken);
        }
        if (!newPassword.equals(newPasswordConfirm)) {
            throw new InvalidPasswordResetInputException("新しいパスワードと確認用のパスワードが一致しません。", rawToken);
        }

        User user = new User();
        user.setId(token.getUserId());
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.updatePassword(user);
        resetTokenRepository.deleteResetTokensByUserId(token.getUserId());
    }

    // 新規登録（SignupService）と同じ規則で確かめる。ユーザーのアドレスは小文字で保存されているので小文字にそろえる
    private String normalizeAndValidateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidPasswordResetRequestInputException("メールアドレスを入力してください。");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > 255) {
            throw new InvalidPasswordResetRequestInputException("メールアドレスは255文字以内で入力してください。");
        }
        if (!EmailValidator.getInstance().isValid(normalizedEmail)) {
            throw new InvalidPasswordResetRequestInputException("メールアドレスの形式で入力してください。");
        }
        String domain = normalizedEmail.substring(normalizedEmail.lastIndexOf('@') + 1);
        if (!ALLOWED_EMAIL_DOMAIN.equals(domain)) {
            throw new InvalidPasswordResetRequestInputException("@morijyobi.ac.jp のメールアドレスを入力してください。");
        }
        return normalizedEmail;
    }

    private InvalidPasswordResetTokenException invalidTokenException() {
        return new InvalidPasswordResetTokenException(
                "URL の有効期限が切れているか、URL が正しくありません。もう一度申請してください。");
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 を使えません", e);
        }
    }
}
