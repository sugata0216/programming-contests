package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.HistoryService;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminHistoryController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class AdminHistoryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HistoryService historyService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    private static LoginUserDetails loginUser(boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail("test@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return new LoginUserDetails(user);
    }

    private static LoginUserDetails admin() {
        return loginUser(true, false);
    }

    private static LoginUserDetails organizer() {
        return loginUser(false, true);
    }

    @Test
    void list_asOrganizer_showsHistory() throws Exception {
        LoginUserDetails organizer = organizer();
        UserViewModel loginUser = new UserViewModel();
        loginUser.setName("太郎");
        TournamentHistoryViewModel tournament = new TournamentHistoryViewModel();
        tournament.setName("春の大会");
        List<TournamentHistoryViewModel> tournaments = List.of(tournament);
        List<Integer> years = List.of(2026, 2025, 2024, 2023);
        when(userService.toViewModel(organizer)).thenReturn(loginUser);
        when(historyService.parseSelectableYear("2026")).thenReturn(2026);
        when(historyService.search("春", 2026)).thenReturn(tournaments);
        when(historyService.years()).thenReturn(years);

        mockMvc.perform(get("/admin/history").param("keyword", "春").param("year", "2026")
                        .with(user(organizer)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/history-list"))
                .andExpect(model().attribute("loginUser", loginUser))
                .andExpect(model().attribute("tournaments", tournaments))
                .andExpect(model().attribute("years", years))
                .andExpect(model().attribute("selectedYear", 2026))
                .andExpect(model().attribute("keyword", "春"));
    }

    @Test
    void list_asAdmin_showsHistory() throws Exception {
        LoginUserDetails admin = admin();
        UserViewModel loginUser = new UserViewModel();
        loginUser.setName("太郎");
        TournamentHistoryViewModel tournament = new TournamentHistoryViewModel();
        tournament.setName("春の大会");
        List<TournamentHistoryViewModel> tournaments = List.of(tournament);
        List<Integer> years = List.of(2026, 2025, 2024, 2023);
        when(userService.toViewModel(admin)).thenReturn(loginUser);
        // モックは Integer を返すメソッドで、何も指定しないと null ではなく 0 を返す
        when(historyService.parseSelectableYear(null)).thenReturn(null);
        when(historyService.search("", null)).thenReturn(tournaments);
        when(historyService.years()).thenReturn(years);

        mockMvc.perform(get("/admin/history").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/history-list"))
                .andExpect(model().attribute("loginUser", loginUser))
                .andExpect(model().attribute("tournaments", tournaments))
                .andExpect(model().attribute("years", years))
                .andExpect(model().attribute("selectedYear", nullValue()))
                .andExpect(model().attribute("keyword", ""));
    }

    @Test
    void list_asUser_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/history").with(user(loginUser(false, false))))
                .andExpect(status().isForbidden());

        verify(historyService, never()).search(any(), any());
    }

    @Test
    void list_notLoggedIn_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin/history"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verify(historyService, never()).search(any(), any());
    }

    @Test
    void list_trimsKeyword() throws Exception {
        when(historyService.parseSelectableYear(null)).thenReturn(null);

        mockMvc.perform(get("/admin/history").param("keyword", " 春 ").with(user(organizer())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("keyword", "春"));

        verify(historyService).search("春", null);
    }

    @Test
    void list_withEmptyYear_showsAllYears() throws Exception {
        when(historyService.parseSelectableYear("")).thenReturn(null);

        mockMvc.perform(get("/admin/history").param("year", "").with(user(organizer())))
                .andExpect(status().isOk());

        verify(historyService).search("", null);
    }

    @Test
    void list_withUnselectableYear_showsAllYears() throws Exception {
        when(historyService.parseSelectableYear("1999")).thenReturn(null);

        mockMvc.perform(get("/admin/history").param("year", "1999").with(user(organizer())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedYear", nullValue()));

        verify(historyService).search("", null);
    }

    @Test
    void list_withNonNumericYear_showsAllYears() throws Exception {
        when(historyService.parseSelectableYear("abc")).thenReturn(null);

        mockMvc.perform(get("/admin/history").param("year", "abc").with(user(organizer())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedYear", nullValue()));

        verify(historyService).parseSelectableYear("abc");
        verify(historyService).search("", null);
    }
}
