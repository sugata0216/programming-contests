package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidPasswordChangeInputException;
import com.example.programmingcontests.form.PasswordChangeForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = PasswordChangeController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class PasswordChangeControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    private LoginUserDetails loginUser(boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail("user@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return new LoginUserDetails(user);
    }

    private MockHttpServletRequestBuilder postForm() {
        return post("/password/change")
                .param("currentPassword", "password1")
                .param("newPassword", "newpass12")
                .param("newPasswordConfirm", "newpass13")
                .with(user(loginUser(false, false)));
    }

    @Test
    void どのロールでも変更画面を開ける() throws Exception {
        for (LoginUserDetails loginUser : new LoginUserDetails[]{
                loginUser(false, false), loginUser(false, true), loginUser(true, false)}) {
            mockMvc.perform(get("/password/change").with(user(loginUser)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("shared/password-change"))
                    .andExpect(content().string(containsString("action=\"/password/change\"")));
        }
    }

    @Test
    void 変更するとログアウトされることを変更画面に出す() throws Exception {
        mockMvc.perform(get("/password/change").with(user(loginUser(false, false))))
                .andExpect(content().string(containsString("パスワードを変更すると自動的にログアウトされます</p>")));
    }

    @Test
    void 成功と失敗の文言を画面に出す() throws Exception {
        mockMvc.perform(get("/password/change").with(user(loginUser(false, false)))
                        .flashAttr("successMessage", "成功の文言")
                        .flashAttr("errorMessage", "失敗の文言"))
                .andExpect(content().string(containsString("role=\"status\">成功の文言</p>")))
                .andExpect(content().string(containsString("role=\"alert\">失敗の文言</p>")));
    }

    @Test
    void 変更するとログアウトしてログイン画面へ移り成功の文言を渡す() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(postForm().session(session).with(csrf()))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("successMessage",
                        "パスワードを変更しました。新しいパスワードでログインしてください。"))
                .andExpect(unauthenticated());
        assertTrue(session.isInvalid());

        PasswordChangeForm expected = new PasswordChangeForm();
        expected.setCurrentPassword("password1");
        expected.setNewPassword("newpass12");
        expected.setNewPasswordConfirm("newpass13");
        verify(userService).changePassword(argThat(expected::equals), argThat(u -> u != null && u.getId() == 1));
    }

    @Test
    void 入力エラーならログインしたまま同じ画面へ戻りエラーだけを渡す() throws Exception {
        MockHttpSession session = new MockHttpSession();
        doThrow(new InvalidPasswordChangeInputException("現在のパスワードが正しくありません。"))
                .when(userService).changePassword(any(), any());

        mockMvc.perform(postForm().session(session).with(csrf()))
                .andExpect(redirectedUrl("/password/change"))
                .andExpect(flash().attribute("errorMessage", "現在のパスワードが正しくありません。"))
                .andExpect(flash().attributeCount(1))
                .andExpect(authenticated());
        assertFalse(session.isInvalid());
    }

    @Test
    void CSRFトークンがなければ403() throws Exception {
        mockMvc.perform(postForm())
                .andExpect(status().isForbidden());

        verify(userService, never()).changePassword(any(), any());
    }
}
