package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.TournamentHistoryNotFoundException;
import com.example.programmingcontests.exception.handler.TournamentHistoryNotFoundExceptionHandler;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.HistoryService;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.RankingViewModel;
import com.example.programmingcontests.viewmodel.TournamentHistoryDetailViewModel;
import com.example.programmingcontests.viewmodel.TournamentHistoryViewModel;
import com.example.programmingcontests.viewmodel.TournamentQuestionViewModel;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminHistoryController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, TournamentHistoryNotFoundExceptionHandler.class})
class AdminHistoryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HistoryService historyService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    // 詳細の画面は、ログイン中のロールでボタンを出し分ける
    @BeforeEach
    void setUp() {
        when(userService.toViewModel(any(LoginUserDetails.class))).thenReturn(userViewModel("ORGANIZER"));
    }

    private static UserViewModel userViewModel(String role) {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setRole(role);
        return viewModel;
    }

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

    private static TournamentHistoryDetailViewModel detail(List<RankingViewModel> rankings, boolean published) {
        TournamentHistoryDetailViewModel detail = new TournamentHistoryDetailViewModel();
        detail.setName("春の大会");
        detail.setDateText("2024/07/21(日) 13:00～15:30");
        detail.setParticipantCount(38);
        detail.setResultPublished(published);
        detail.setRankings(rankings);
        TournamentQuestionViewModel question = new TournamentQuestionViewModel();
        question.setNumber(1);
        question.setName("FizzBuzz");
        question.setDifficultyName("初級");
        question.setDifficultyClass("beginner");
        detail.setQuestions(List.of(question));
        return detail;
    }

    private static RankingViewModel first() {
        RankingViewModel ranking = new RankingViewModel();
        ranking.setRank(1);
        ranking.setUserName("ディオ");
        ranking.setScoreText("1,400");
        ranking.setItemClass("rank-first");
        ranking.setNumberClass("first");
        ranking.setCrown(true);
        return ranking;
    }

    @Test
    void 詳細を表示する() throws Exception {
        LoginUserDetails organizer = organizer();
        UserViewModel loginUser = new UserViewModel();
        TournamentHistoryDetailViewModel detail = detail(List.of(first()), false);
        when(userService.toViewModel(organizer)).thenReturn(loginUser);
        when(historyService.getDetail("spring")).thenReturn(detail);

        mockMvc.perform(get("/admin/history/spring").with(user(organizer)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/history-detail"))
                .andExpect(model().attribute("loginUser", loginUser))
                .andExpect(model().attribute("detail", detail))
                .andExpect(content().string(containsString("春の大会")))
                .andExpect(content().string(containsString("2024/07/21(日) 13:00～15:30")))
                .andExpect(content().string(containsString("参加者 38人")))
                .andExpect(content().string(containsString("ディオ")))
                .andExpect(content().string(containsString("1,400")))
                .andExpect(content().string(containsString("全1問")))
                .andExpect(content().string(containsString("FizzBuzz")))
                .andExpect(content().string(containsString("結果 未公開")))
                .andExpect(content().string(containsString("この大会の結果はまだ公開されていません")));
    }

    @Test
    void 開ける問題だけ問題詳細へのリンクにする() throws Exception {
        TournamentHistoryDetailViewModel detail = detail(List.of(first()), false);
        TournamentQuestionViewModel question = detail.getQuestions().get(0);
        question.setId(12);
        question.setLinkable(true);
        when(historyService.getDetail("spring")).thenReturn(detail);

        mockMvc.perform(get("/admin/history/spring").with(user(organizer())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin/questions/12\"")))
                .andExpect(content().string(containsString("class=\"arrow\"")));

        question.setLinkable(false);
        mockMvc.perform(get("/admin/history/spring").with(user(organizer())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("FizzBuzz")))
                .andExpect(content().string(containsString("初級")))
                .andExpect(content().string(not(containsString("/admin/questions/"))))
                .andExpect(content().string(not(containsString("href=\"#\""))))
                .andExpect(content().string(not(containsString("class=\"arrow\""))));
    }

    @Test
    void 公開済みならお知らせを出さない() throws Exception {
        when(historyService.getDetail("spring")).thenReturn(detail(List.of(first()), true));

        mockMvc.perform(get("/admin/history/spring").with(user(admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("結果 公開済み")))
                .andExpect(content().string(not(containsString("この大会の結果はまだ公開されていません"))));
    }

    @Test
    void 未公開なら大会運営にだけ公開のボタンを出す() throws Exception {
        TournamentHistoryDetailViewModel detail = detail(List.of(first()), false);
        detail.setId(7);
        when(historyService.getDetail("spring")).thenReturn(detail);

        mockMvc.perform(get("/admin/history/spring").with(user(organizer())))
                .andExpect(content().string(containsString("action=\"/admin/tournaments/7/results/publish\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));

        when(userService.toViewModel(any(LoginUserDetails.class))).thenReturn(userViewModel("ADMIN"));
        mockMvc.perform(get("/admin/history/spring").with(user(admin())))
                .andExpect(content().string(containsString("この大会の結果はまだ公開されていません")))
                .andExpect(content().string(not(containsString("結果を公開する"))));
    }

    @Test
    void 公開のあとの文言を出す() throws Exception {
        when(historyService.getDetail("spring")).thenReturn(detail(List.of(first()), true));

        mockMvc.perform(get("/admin/history/spring").with(user(organizer())).flashAttr("successMessage", "結果を公開しました"))
                .andExpect(content().string(containsString("結果を公開しました")));
        mockMvc.perform(get("/admin/history/spring").with(user(organizer())).flashAttr("errorMessage", "結果はすでに公開されています"))
                .andExpect(content().string(containsString("結果はすでに公開されています")));
    }

    @Test
    void 順位がなければまだ順位はありませんと出す() throws Exception {
        when(historyService.getDetail("spring")).thenReturn(detail(List.of(), false));

        mockMvc.perform(get("/admin/history/spring").with(user(organizer())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("まだ順位はありません。")));
    }

    @Test
    void 大会がなければ一覧へ戻す() throws Exception {
        when(historyService.getDetail("none")).thenThrow(new TournamentHistoryNotFoundException("大会が見つかりません。"));

        mockMvc.perform(get("/admin/history/none").with(user(organizer())))
                .andExpect(redirectedUrl("/admin/history"))
                .andExpect(flash().attribute("errorMessage", "大会が見つかりません。"));
    }

    @Test
    void 利用者は詳細を開けない() throws Exception {
        mockMvc.perform(get("/admin/history/spring").with(user(loginUser(false, false))))
                .andExpect(status().isForbidden());

        verify(historyService, never()).getDetail(any());
    }

    @Test
    void 一覧に詳細へのリンクと文言を出す() throws Exception {
        TournamentHistoryViewModel tournament = new TournamentHistoryViewModel();
        tournament.setName("春の大会");
        tournament.setUrl("spring");
        tournament.setStartDateText("2026年8月3日(月)");
        tournament.setResultPublished(false);
        when(historyService.parseSelectableYear(null)).thenReturn(null);
        when(historyService.search("", null)).thenReturn(List.of(tournament));
        when(historyService.years()).thenReturn(List.of(2026, 2025));

        mockMvc.perform(get("/admin/history").with(user(organizer())).flashAttr("errorMessage", "大会が見つかりません。"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin/history/spring\"")))
                .andExpect(content().string(containsString("2026年8月3日(月)")))
                .andExpect(content().string(containsString("結果 未公開")))
                .andExpect(content().string(containsString("value=\"2025\"")))
                .andExpect(content().string(containsString("大会が見つかりません。")));
    }
}
