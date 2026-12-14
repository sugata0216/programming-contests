package com.example.programmingcontests.controller;

import com.example.programmingcontests.exception.InvalidPasswordResetInputException;
import com.example.programmingcontests.exception.InvalidPasswordResetRequestInputException;
import com.example.programmingcontests.exception.InvalidPasswordResetTokenException;
import com.example.programmingcontests.exception.handler.InvalidPasswordResetInputExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidPasswordResetRequestInputExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidPasswordResetTokenExceptionHandler;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// どの URL も未ログインで使う
@WebMvcTest(controllers = PasswordResetController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class,
        InvalidPasswordResetRequestInputExceptionHandler.class, InvalidPasswordResetTokenExceptionHandler.class,
        InvalidPasswordResetInputExceptionHandler.class})
class PasswordResetControllerTest {
    private static final String TOKEN_ERROR = "URL の有効期限が切れているか、URL が正しくありません。もう一度申請してください。";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void 申請の画面を開ける() throws Exception {
        mockMvc.perform(get("/password/reset"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/password-reset-request"));
    }

    @Test
    void 申請すると申請の画面へ戻り受付の文言を出す() throws Exception {
        mockMvc.perform(post("/password/reset").param("email", "taro@morijyobi.ac.jp").with(csrf()))
                .andExpect(redirectedUrl("/password/reset"))
                .andExpect(flash().attribute("successMessage",
                        "入力したメールアドレスが登録されていれば、パスワード再設定用の URL を送りました"));

        verify(passwordResetService).requestReset(argThat(form -> "taro@morijyobi.ac.jp".equals(form.getEmail())));
    }

    @Test
    void 申請の入力エラーなら入力値を渡して戻る() throws Exception {
        doThrow(new InvalidPasswordResetRequestInputException("@morijyobi.ac.jp のメールアドレスを入力してください。"))
                .when(passwordResetService).requestReset(any());

        mockMvc.perform(post("/password/reset").param("email", "taro@example.com").with(csrf()))
                .andExpect(redirectedUrl("/password/reset"))
                .andExpect(flash().attribute("errorMessage", "@morijyobi.ac.jp のメールアドレスを入力してください。"))
                .andExpect(flash().attribute("email", "taro@example.com"));
    }

    @Test
    void 申請の画面に入力値と文言を表示する() throws Exception {
        mockMvc.perform(get("/password/reset")
                        .flashAttr("email", "taro@example.com").flashAttr("errorMessage", "エラーです"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"taro@example.com\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("エラーです")));
    }

    @Test
    void 再設定の画面を開ける() throws Exception {
        mockMvc.perform(get("/password/reset/new").param("token", "abc"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/password-reset"))
                .andExpect(model().attribute("token", "abc"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"token\" value=\"abc\"")));

        verify(passwordResetService).checkToken("abc");
    }

    @Test
    void トークンが使えなければ申請の画面へ戻る() throws Exception {
        doThrow(new InvalidPasswordResetTokenException(TOKEN_ERROR)).when(passwordResetService).checkToken("old");

        mockMvc.perform(get("/password/reset/new").param("token", "old"))
                .andExpect(redirectedUrl("/password/reset"))
                .andExpect(flash().attribute("errorMessage", TOKEN_ERROR));
    }

    @Test
    void 再設定するとログイン画面へ移る() throws Exception {
        mockMvc.perform(post("/password/reset/new")
                        .param("token", "abc").param("newPassword", "newpass12").param("newPasswordConfirm", "newpass12")
                        .with(csrf()))
                .andExpect(redirectedUrl("/login?reset"));

        verify(passwordResetService).resetPassword(argThat(form -> "abc".equals(form.getToken())
                && "newpass12".equals(form.getNewPassword()) && "newpass12".equals(form.getNewPasswordConfirm())));
    }

    @Test
    void 再設定の入力エラーならトークン付きで戻る() throws Exception {
        doThrow(new InvalidPasswordResetInputException("新しいパスワードと確認用のパスワードが一致しません。", "abc"))
                .when(passwordResetService).resetPassword(any());

        mockMvc.perform(post("/password/reset/new")
                        .param("token", "abc").param("newPassword", "newpass12").param("newPasswordConfirm", "newpass13")
                        .with(csrf()))
                .andExpect(redirectedUrl("/password/reset/new?token=abc"))
                .andExpect(flash().attribute("errorMessage", "新しいパスワードと確認用のパスワードが一致しません。"));
    }

    @Test
    void 再設定のトークンが使えなければ申請の画面へ戻る() throws Exception {
        doThrow(new InvalidPasswordResetTokenException(TOKEN_ERROR)).when(passwordResetService).resetPassword(any());

        mockMvc.perform(post("/password/reset/new")
                        .param("token", "old").param("newPassword", "newpass12").param("newPasswordConfirm", "newpass12")
                        .with(csrf()))
                .andExpect(redirectedUrl("/password/reset"))
                .andExpect(flash().attribute("errorMessage", TOKEN_ERROR));
    }
}
