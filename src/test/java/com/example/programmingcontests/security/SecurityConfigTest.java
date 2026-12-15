package com.example.programmingcontests.security;

import com.example.programmingcontests.controller.LoginController;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.service.LoginUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = LoginController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class SecurityConfigTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    private User createUser(String mail, boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail(mail);
        user.setName("太郎");
        user.setPassword(new BCryptPasswordEncoder().encode("password1"));
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return user;
    }

    private LoginUserDetails loginUser() {
        return new LoginUserDetails(createUser("user@example.com", false, false));
    }

    private LoginUserDetails loginOrganizer() {
        return new LoginUserDetails(createUser("organizer@example.com", false, true));
    }

    private LoginUserDetails loginAdmin() {
        return new LoginUserDetails(createUser("admin@example.com", true, false));
    }

    // ログイン・ログアウト

    @Test
    void loginPage_isPublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"));
    }

    @Test
    void login_user_redirectsToTop() throws Exception {
        when(userRepository.getUserByMail("user@example.com")).thenReturn(createUser("user@example.com", false, false));

        mockMvc.perform(formLogin("/login").userParameter("mail").user("user@example.com").password("password1"))
                .andExpect(redirectedUrl("/top"));
    }

    @Test
    void login_organizer_redirectsToAdminMenu() throws Exception {
        when(userRepository.getUserByMail("organizer@example.com")).thenReturn(createUser("organizer@example.com", false, true));

        mockMvc.perform(formLogin("/login").userParameter("mail").user("organizer@example.com").password("password1"))
                .andExpect(redirectedUrl("/admin/menu"));
    }

    @Test
    void login_admin_redirectsToAdminMenu() throws Exception {
        when(userRepository.getUserByMail("admin@example.com")).thenReturn(createUser("admin@example.com", true, false));

        mockMvc.perform(formLogin("/login").userParameter("mail").user("admin@example.com").password("password1"))
                .andExpect(redirectedUrl("/admin/menu"));
    }

    @Test
    void login_wrongPassword_redirectsToError() throws Exception {
        when(userRepository.getUserByMail("user@example.com")).thenReturn(createUser("user@example.com", false, false));

        mockMvc.perform(formLogin("/login").userParameter("mail").user("user@example.com").password("wrong"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void login_unknownMail_redirectsToError() throws Exception {
        when(userRepository.getUserByMail("none@example.com")).thenReturn(null);

        mockMvc.perform(formLogin("/login").userParameter("mail").user("none@example.com").password("password1"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void login_withoutCsrf_isForbidden() throws Exception {
        mockMvc.perform(post("/login").param("mail", "user@example.com").param("password", "password1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_success_erasesPassword() throws Exception {
        when(userRepository.getUserByMail("user@example.com")).thenReturn(createUser("user@example.com", false, false));

        mockMvc.perform(formLogin("/login").userParameter("mail").user("user@example.com").password("password1"))
                .andExpect(authenticated().withAuthentication(auth ->
                        assertNull(((LoginUserDetails) auth.getPrincipal()).getPassword())));
    }

    @Test
    void logout_redirectsToLoginLogout() throws Exception {
        mockMvc.perform(post("/logout").with(user(loginUser())).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }

    // アクセス制御

    @Test
    void anonymous_adminMenu_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin/menu"))
                .andExpect(status().is3xxRedirection())
                .andExpect(result -> assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login")));
    }

    @Test
    void anonymous_api_returns401() throws Exception {
        mockMvc.perform(get("/api/anything"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymous_staticCss_isNotRedirected() throws Exception {
        mockMvc.perform(get("/css/fragments/header-admin.css"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymous_signupAndReset_areNotRedirected() throws Exception {
        mockMvc.perform(get("/signup/x"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/password/reset/x"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/email-verification"))
                .andExpect(status().isNotFound());
    }

    @Test
    void user_cannotOpenAdminMenu() throws Exception {
        mockMvc.perform(get("/admin/menu").with(user(loginUser())))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizer_canOpenAdminMenu() throws Exception {
        mockMvc.perform(get("/admin/menu").with(user(loginOrganizer())))
                .andExpect(status().isNotFound());
    }

    @Test
    void organizer_cannotOpenTop() throws Exception {
        mockMvc.perform(get("/top").with(user(loginOrganizer())))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizer_cannotOpenAdminUsers() throws Exception {
        mockMvc.perform(get("/admin/users/x").with(user(loginOrganizer())))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canOpenAdminUsersApi() throws Exception {
        mockMvc.perform(get("/api/admin/users/x").with(user(loginAdmin())))
                .andExpect(status().isNotFound());
    }

    @Test
    void organizer_api_admin_isAllowed_api_user_isForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/x").with(user(loginOrganizer())))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/x").with(user(loginOrganizer())))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyOrganizer_canPublishResult() throws Exception {
        String url = "/admin/tournaments/1/results/publish";
        mockMvc.perform(post(url).with(user(loginOrganizer())).with(csrf()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(url).with(user(loginAdmin())).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).with(user(loginUser())).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_canOpenTop_and_sharedPages() throws Exception {
        for (String url : new String[]{"/top", "/history/x", "/password/change", "/settings"}) {
            mockMvc.perform(get(url).with(user(loginUser())))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void admin_cannotOpenTop() throws Exception {
        mockMvc.perform(get("/top").with(user(loginAdmin())))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_cannotOpenAdminUsers() throws Exception {
        mockMvc.perform(get("/admin/users/x").with(user(loginUser())))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_cannotCallAdminApi() throws Exception {
        mockMvc.perform(get("/api/admin/x").with(user(loginUser())))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymous_sharedPages_redirectToLogin() throws Exception {
        for (String url : new String[]{"/settings", "/password/change", "/history/x"}) {
            mockMvc.perform(get(url))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(result -> assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login")));
        }
    }

    @Test
    void admin_canOpenSharedPages() throws Exception {
        for (String url : new String[]{"/history/x", "/password/change", "/settings"}) {
            mockMvc.perform(get(url).with(user(loginAdmin())))
                    .andExpect(status().isNotFound());
        }
    }
}
