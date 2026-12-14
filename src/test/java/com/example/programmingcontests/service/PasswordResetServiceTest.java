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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {
    private static final String TOKEN_ERROR = "URL の有効期限が切れているか、URL が正しくありません。もう一度申請してください。";

    private UserRepository userRepository;
    private ResetTokenRepository resetTokenRepository;
    private PasswordEncoder passwordEncoder;
    private PasswordResetMailSender mailSender;
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        resetTokenRepository = mock(ResetTokenRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        mailSender = mock(PasswordResetMailSender.class);
        service = new PasswordResetService(userRepository, resetTokenRepository, passwordEncoder, mailSender,
                "http://localhost:8080");
    }

    private static String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }

    private PasswordResetRequestForm requestForm(String email) {
        PasswordResetRequestForm form = new PasswordResetRequestForm();
        form.setEmail(email);
        return form;
    }

    private User user() {
        User user = new User();
        user.setId(5);
        user.setMail("taro@morijyobi.ac.jp");
        return user;
    }

    private PasswordResetForm resetForm(String token, String newPassword, String newPasswordConfirm) {
        PasswordResetForm form = new PasswordResetForm();
        form.setToken(token);
        form.setNewPassword(newPassword);
        form.setNewPasswordConfirm(newPasswordConfirm);
        return form;
    }

    private ResetToken usableToken() {
        ResetToken token = new ResetToken();
        token.setId(9);
        token.setUserId(5);
        return token;
    }

    @Test
    void 申請するとトークンを保存してメールを予約する() throws Exception {
        when(userRepository.getUserByMail("taro@morijyobi.ac.jp")).thenReturn(user());

        service.requestReset(requestForm("taro@morijyobi.ac.jp"));

        ArgumentCaptor<ResetToken> tokenCaptor = ArgumentCaptor.forClass(ResetToken.class);
        InOrder inOrder = inOrder(resetTokenRepository, mailSender);
        inOrder.verify(resetTokenRepository).deleteResetTokensByUserId(5);
        inOrder.verify(resetTokenRepository).insertResetToken(tokenCaptor.capture());
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        inOrder.verify(mailSender).sendAfterCommit(eq("taro@morijyobi.ac.jp"), urlCaptor.capture());

        ResetToken saved = tokenCaptor.getValue();
        assertTrue(saved.getToken().matches("[0-9a-f]{64}"));
        assertEquals(5, saved.getUserId());
        long minutes = Duration.between(OffsetDateTime.now(), saved.getExpiredDate()).toMinutes();
        assertTrue(minutes >= 59 && minutes <= 60, "期限が今から約60分後: " + minutes);

        String prefix = "http://localhost:8080/password/reset/new?token=";
        String url = urlCaptor.getValue();
        assertTrue(url.startsWith(prefix));
        String rawToken = url.substring(prefix.length());
        assertTrue(rawToken.matches("[A-Za-z0-9_-]{43}"));
        assertEquals(saved.getToken(), sha256(rawToken));
    }

    @Test
    void 大文字を交えたアドレスでも小文字にして探す() {
        service.requestReset(requestForm(" Taro@Morijyobi.ac.jp "));

        verify(userRepository).getUserByMail("taro@morijyobi.ac.jp");
    }

    @Test
    void 登録されていないアドレスなら何もしない() {
        when(userRepository.getUserByMail(anyString())).thenReturn(null);

        service.requestReset(requestForm("nobody@morijyobi.ac.jp"));

        verify(resetTokenRepository, never()).deleteResetTokensByUserId(anyInt());
        verify(resetTokenRepository, never()).insertResetToken(any());
        verify(mailSender, never()).sendAfterCommit(any(), any());
    }

    private void assertRequestRejected(String email, String message) {
        InvalidPasswordResetRequestInputException e = assertThrows(InvalidPasswordResetRequestInputException.class,
                () -> service.requestReset(requestForm(email)));
        assertEquals(message, e.getMessage());
    }

    @Test
    void メールアドレスが正しくなければエラー() {
        assertRequestRejected(null, "メールアドレスを入力してください。");
        assertRequestRejected("  ", "メールアドレスを入力してください。");
        assertRequestRejected("a".repeat(240) + "@morijyobi.ac.jp", "メールアドレスは255文字以内で入力してください。");
        assertRequestRejected("not-an-address", "メールアドレスの形式で入力してください。");
        assertRequestRejected("taro@example.com", "@morijyobi.ac.jp のメールアドレスを入力してください。");

        verify(userRepository, never()).getUserByMail(any());
    }

    @Test
    void トークンが正しければ確認を通る() throws Exception {
        when(resetTokenRepository.getUsableResetToken(sha256("abc"))).thenReturn(usableToken());

        assertDoesNotThrow(() -> service.checkToken("abc"));
    }

    @Test
    void トークンが正しくなければ確認でエラー() {
        for (String token : new String[]{null, "", "unknown"}) {
            InvalidPasswordResetTokenException e = assertThrows(InvalidPasswordResetTokenException.class,
                    () -> service.checkToken(token));
            assertEquals(TOKEN_ERROR, e.getMessage());
        }
        // null と空では DB を見ない
        verify(resetTokenRepository, times(1)).getUsableResetToken(any());
    }

    @Test
    void パスワードを再設定する() throws Exception {
        when(resetTokenRepository.getUsableResetTokenForUpdate(sha256("abc"))).thenReturn(usableToken());
        when(passwordEncoder.encode("newpass12")).thenReturn("hashed");

        service.resetPassword(resetForm("abc", "newpass12", "newpass12"));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        InOrder inOrder = inOrder(userRepository, resetTokenRepository);
        inOrder.verify(userRepository).updatePassword(userCaptor.capture());
        inOrder.verify(resetTokenRepository).deleteResetTokensByUserId(5);
        assertEquals(5, userCaptor.getValue().getId());
        assertEquals("hashed", userCaptor.getValue().getPassword());
    }

    @Test
    void トークンが使えなければ再設定できない() {
        InvalidPasswordResetTokenException e = assertThrows(InvalidPasswordResetTokenException.class,
                () -> service.resetPassword(resetForm("unknown", "newpass12", "newpass12")));

        assertEquals(TOKEN_ERROR, e.getMessage());
        verify(userRepository, never()).updatePassword(any());
        verify(resetTokenRepository, never()).deleteResetTokensByUserId(anyInt());
    }

    private void assertResetRejected(String newPassword, String newPasswordConfirm, String message) throws Exception {
        when(resetTokenRepository.getUsableResetTokenForUpdate(sha256("abc"))).thenReturn(usableToken());

        InvalidPasswordResetInputException e = assertThrows(InvalidPasswordResetInputException.class,
                () -> service.resetPassword(resetForm("abc", newPassword, newPasswordConfirm)));

        assertEquals(message, e.getMessage());
        assertEquals("abc", e.getToken());
    }

    @Test
    void 新しいパスワードが正しくなければ再設定できない() throws Exception {
        assertResetRejected(null, "newpass12", "すべての項目を入力してください。");
        assertResetRejected("newpass12", " ", "すべての項目を入力してください。");
        assertResetRejected("short1", "short1", "新しいパスワードは半角英数字8〜72文字で入力してください。");
        assertResetRejected("newpass12", "newpass13", "新しいパスワードと確認用のパスワードが一致しません。");

        verify(userRepository, never()).updatePassword(any());
        verify(resetTokenRepository, never()).deleteResetTokensByUserId(anyInt());
    }
}
