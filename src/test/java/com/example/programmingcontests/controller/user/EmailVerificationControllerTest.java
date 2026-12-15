package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.controller.LoginController;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidEmailVerificationTokenException;
import com.example.programmingcontests.exception.handler.InvalidEmailVerificationTokenExceptionHandler;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.EmailVerificationService;
import com.example.programmingcontests.service.LoginUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

// ログイン画面の表示とログイン後の行き先まで、続けて確かめる
@WebMvcTest(controllers = {EmailVerificationController.class, LoginController.class})
@Import({SecurityConfig.class, LoginUserDetailsService.class, InvalidEmailVerificationTokenExceptionHandler.class})
class EmailVerificationControllerTest {
    private static final String SUCCESS = "メール認証が完了しました。ログインしてください";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmailVerificationService emailVerificationService;

    @MockitoBean
    private UserRepository userRepository;

    private User createUser(boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail("user@example.com");
        user.setName("太郎");
        user.setPassword(new BCryptPasswordEncoder().encode("password1"));
        user.setOrganizer(isOrganizer);
        return user;
    }

    private MockHttpServletRequestBuilder login(MockHttpSession session) {
        return post("/login").session(session).with(csrf())
                .param("mail", "user@example.com").param("password", "password1");
    }

    // 未ログインで認証 URL を開き、行き先が入ったセッションを返す
    private MockHttpSession openUrl() throws Exception {
        when(emailVerificationService.verify("abc")).thenReturn("spring");
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/email-verification").param("token", "abc").session(session))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("successMessage", SUCCESS))
                .andExpect(request().sessionAttribute(SecurityConfig.LOGIN_DESTINATION, "/programmingContests/spring"));
        return session;
    }

    @Test
    void 未ログインで開くとログイン画面を通って大会の詳細へ1回だけ進む() throws Exception {
        MockHttpSession session = openUrl();
        when(userRepository.getUserByMail("user@example.com")).thenAnswer(invocation -> createUser(false));

        mockMvc.perform(login(session)).andExpect(redirectedUrl("/programmingContests/spring"));
        mockMvc.perform(login(session)).andExpect(redirectedUrl("/top"));
    }

    @Test
    void 大会運営がログインしたら運営メニューへ進む() throws Exception {
        MockHttpSession session = openUrl();
        when(userRepository.getUserByMail("user@example.com")).thenReturn(createUser(true));

        mockMvc.perform(login(session)).andExpect(redirectedUrl("/admin/menu"));
    }

    @Test
    void 利用者としてログイン中ならそのまま大会の詳細へ進む() throws Exception {
        when(emailVerificationService.verify("abc")).thenReturn("spring");

        mockMvc.perform(get("/email-verification").param("token", "abc")
                        .with(user(new LoginUserDetails(createUser(false)))))
                .andExpect(redirectedUrl("/programmingContests/spring"));
    }

    @Test
    void 使えないURLやトークンなしならエラーを出してログイン画面へ戻す() throws Exception {
        String message = "URL が正しくないか、有効期限が切れています";
        when(emailVerificationService.verify("bad")).thenThrow(new InvalidEmailVerificationTokenException(message));
        when(emailVerificationService.verify(null)).thenThrow(new InvalidEmailVerificationTokenException(message));

        mockMvc.perform(get("/email-verification").param("token", "bad"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("errorMessage", message));
        mockMvc.perform(get("/email-verification"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    @Test
    void ログイン画面に文言が出る() throws Exception {
        mockMvc.perform(get("/login").flashAttr("successMessage", SUCCESS))
                .andExpect(content().string(containsString(SUCCESS)));
        mockMvc.perform(get("/login").flashAttr("errorMessage", "だめでした"))
                .andExpect(content().string(containsString("だめでした")));
    }
}
