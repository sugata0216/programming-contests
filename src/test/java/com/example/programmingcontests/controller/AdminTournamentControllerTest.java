package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.exception.ScoreboardNotAvailableException;
import com.example.programmingcontests.exception.TournamentNotEditableException;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.exception.TournamentNotPublishableException;
import com.example.programmingcontests.exception.TournamentNotStartableException;
import com.example.programmingcontests.exception.TournamentResultNotPublishableException;
import com.example.programmingcontests.exception.handler.DuplicateTournamentUrlExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidTournamentInputExceptionHandler;
import com.example.programmingcontests.exception.handler.ScoreboardNotAvailableExceptionHandler;
import com.example.programmingcontests.exception.handler.TournamentNotEditableExceptionHandler;
import com.example.programmingcontests.exception.handler.TournamentNotFoundExceptionHandler;
import com.example.programmingcontests.exception.handler.TournamentNotPublishableExceptionHandler;
import com.example.programmingcontests.exception.handler.TournamentNotStartableExceptionHandler;
import com.example.programmingcontests.exception.handler.TournamentResultNotPublishableExceptionHandler;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.EntryUserService;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.RankingService;
import com.example.programmingcontests.service.TournamentService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.AdminTournamentDetailViewModel;
import com.example.programmingcontests.viewmodel.ParticipantPageViewModel;
import com.example.programmingcontests.viewmodel.ParticipantViewModel;
import com.example.programmingcontests.viewmodel.QuestionViewModel;
import com.example.programmingcontests.viewmodel.RankingViewModel;
import com.example.programmingcontests.viewmodel.ScoreboardViewModel;
import com.example.programmingcontests.viewmodel.TournamentQuestionViewModel;
import com.example.programmingcontests.viewmodel.TournamentViewModel;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.StringUtils;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminTournamentController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, InvalidTournamentInputExceptionHandler.class,
        DuplicateTournamentUrlExceptionHandler.class, TournamentNotFoundExceptionHandler.class,
        TournamentNotEditableExceptionHandler.class, TournamentNotPublishableExceptionHandler.class,
        TournamentNotStartableExceptionHandler.class, TournamentResultNotPublishableExceptionHandler.class,
        ScoreboardNotAvailableExceptionHandler.class})
class AdminTournamentControllerTest {
    private static final String DUPLICATE_MESSAGE =
            "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TournamentService tournamentService;

    @MockitoBean
    private EntryUserService entryUserService;

    @MockitoBean
    private RankingService rankingService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    private LoginUserDetails loginUser(int id, boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(id);
        user.setMail("user" + id + "@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return new LoginUserDetails(user);
    }

    private MockHttpServletRequestBuilder validPost() {
        return post("/admin/tournaments")
                .with(user(loginUser(2, false, true)))
                .with(csrf())
                .param("name", "春の大会")
                .param("date", "2099-04-01T10:00")
                .param("timeLimit", "120")
                .param("description", "概要")
                .param("url", "spring-2099")
                .param("stopRemainingTime", "30");
    }

    private void assertFilledForm(TournamentForm form) {
        assertEquals("春の大会", form.getName());
        assertEquals("2099-04-01T10:00", form.getDate());
        assertEquals("120", form.getTimeLimit());
        assertEquals("概要", form.getDescription());
        assertEquals("spring-2099", form.getUrl());
        assertEquals("30", form.getStopRemainingTime());
    }

    private TournamentForm filledForm() {
        TournamentForm form = new TournamentForm();
        form.setName("春の大会");
        form.setDate("2099-04-01T10:00");
        form.setTimeLimit("120");
        form.setDescription("概要");
        form.setUrl("spring-2099");
        form.setStopRemainingTime("30");
        return form;
    }

    @Test
    void 大会運営で作成画面を開くと空のフォームとloginUserが入る() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        when(userService.toViewModel(any())).thenReturn(viewModel);

        mockMvc.perform(get("/admin/tournaments/new").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tournament-form"))
                .andExpect(model().attribute("loginUser", viewModel))
                .andExpect(model().attribute("tournamentForm", new TournamentForm()));
    }

    @Test
    void 管理者でも作成画面を開ける() throws Exception {
        mockMvc.perform(get("/admin/tournaments/new").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk());
    }

    @Test
    void 利用者で作成画面を開くと403() throws Exception {
        mockMvc.perform(get("/admin/tournaments/new").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/tournaments").with(user(loginUser(3, false, false))).with(csrf())
                        .param("name", "春の大会"))
                .andExpect(status().isForbidden());

        verify(tournamentService, never()).createTournament(any());
    }

    @Test
    void 保存すると一覧へリダイレクトしsuccessMessageを渡す() throws Exception {
        mockMvc.perform(validPost())
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("successMessage", "大会を下書きとして保存しました"));

        ArgumentCaptor<TournamentForm> captor = ArgumentCaptor.forClass(TournamentForm.class);
        verify(tournamentService).createTournament(captor.capture());
        assertFilledForm(captor.getValue());
    }

    @Test
    void 入力エラーなら作成画面へ戻し入力値とエラーを渡す() throws Exception {
        doThrow(new InvalidTournamentInputException("大会名を入力してください"))
                .when(tournamentService).createTournament(any());

        var result = mockMvc.perform(validPost())
                .andExpect(redirectedUrl("/admin/tournaments/new"))
                .andExpect(flash().attribute("errorMessage", "大会名を入力してください"))
                .andReturn();

        assertFilledForm((TournamentForm) result.getFlashMap().get("tournamentForm"));
    }

    @Test
    void URLが重複したら作成画面へ戻しURLを含む入力値と文言を渡す() throws Exception {
        doThrow(new DuplicateTournamentUrlException(DUPLICATE_MESSAGE))
                .when(tournamentService).createTournament(any());

        var result = mockMvc.perform(validPost())
                .andExpect(redirectedUrl("/admin/tournaments/new"))
                .andExpect(flash().attribute("errorMessage", DUPLICATE_MESSAGE))
                .andReturn();

        assertFilledForm((TournamentForm) result.getFlashMap().get("tournamentForm"));
    }

    @Test
    void エラーのあと作成画面を開くとフラッシュのフォームが使われる() throws Exception {
        TournamentForm form = filledForm();

        mockMvc.perform(get("/admin/tournaments/new").with(user(loginUser(2, false, true)))
                        .flashAttr("tournamentForm", form))
                .andExpect(status().isOk())
                .andExpect(model().attribute("tournamentForm", form));
    }

    @Test
    void 作成画面は空の入力欄を出し作成のURLへ送る() throws Exception {
        when(tournamentService.getEntryUrlPrefix()).thenReturn("https://contests.example.com/programmingContests/");

        mockMvc.perform(get("/admin/tournaments/new").with(user(loginUser(2, false, true))))
                .andExpect(content().string(containsString("action=\"/admin/tournaments\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("新規作成")))
                .andExpect(content().string(containsString("下書き保存")))
                .andExpect(content().string(containsString("https://contests.example.com/programmingContests/")))
                .andExpect(content().string(not(containsString("暴品華章"))));
    }

    @Test
    void 編集画面は入力値と選んだ問題とエラーを出し更新のURLへ送る() throws Exception {
        TournamentForm form = filledForm();
        form.setName("春の大会\"<b>");
        form.setDescription("\n1行空けた概要</textarea>");
        form.setQuestionIds(List.of("5", "3"));
        QuestionViewModel option = new QuestionViewModel();
        option.setId(3);
        option.setLabel("二分探索 (やさしい)");
        when(tournamentService.getEditForm(7)).thenReturn(form);
        when(tournamentService.getQuestionOptions()).thenReturn(List.of(option));

        String html = mockMvc.perform(get("/admin/tournaments/7/edit").with(user(loginUser(2, false, true)))
                        .flashAttr("errorMessage", "大会名を入力してください"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString().replace("\r\n", "\n");

        assertTrue(html.contains("action=\"/admin/tournaments/7\""));
        assertTrue(html.contains("更新する"));
        assertTrue(html.contains("大会名を入力してください"));
        assertTrue(html.contains("value=\"春の大会&quot;&lt;b&gt;\""));
        // textarea の直後の改行はブラウザが捨てるので、1つ多く出す
        assertTrue(html.contains(">\n\n1行空けた概要&lt;/textarea&gt;</textarea>"));
        assertTrue(html.contains("value=\"2099-04-01T10:00\""));
        assertTrue(html.contains("value=\"120\""));
        assertTrue(html.contains("value=\"spring-2099\""));
        assertTrue(html.contains("value=\"30\""));
        assertTrue(html.contains("<li data-id=\"3\">二分探索 (やさしい)</li>"));
        assertTrue(html.indexOf("<li>5</li>") < html.indexOf("<li>3</li>"));
        assertTrue(html.contains("<li>5</li>"));
    }

    private List<String> postedQuestionIds() {
        ArgumentCaptor<TournamentForm> captor = ArgumentCaptor.forClass(TournamentForm.class);
        verify(tournamentService).createTournament(captor.capture());
        return captor.getValue().getQuestionIds();
    }

    @Test
    void 作成画面を開くと出題の選択肢が入る() throws Exception {
        QuestionViewModel option = new QuestionViewModel();
        option.setId(3);
        option.setLabel("二分探索 (やさしい)");
        when(tournamentService.getQuestionOptions()).thenReturn(List.of(option));

        mockMvc.perform(get("/admin/tournaments/new").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(model().attribute("questionOptions", List.of(option)));
    }

    @Test
    void 選んだ問題が画面の上からの順番でformに入る() throws Exception {
        mockMvc.perform(validPost().param("questionIds", "5", "3"));

        assertEquals(List.of("5", "3"), postedQuestionIds());
    }

    @Test
    void 問題を送らなければquestionIdsは空になる() throws Exception {
        mockMvc.perform(validPost());

        assertEquals(List.of(), postedQuestionIds());
    }

    @Test
    void 未選択の行が1行だけでも空の値として届く() throws Exception {
        mockMvc.perform(validPost().param("questionIds", " "));

        assertEquals(List.of(""), postedQuestionIds());
    }

    @Test
    void カンマ区切りの1つの値は複数の問題として届く() throws Exception {
        mockMvc.perform(validPost().param("questionIds", "1,2"));

        assertEquals(List.of("1", "2"), postedQuestionIds());
    }

    @Test
    void 入力エラーのときquestionIdsを順番も値もそのまま戻す() throws Exception {
        doThrow(new InvalidTournamentInputException("出題できない問題が選ばれています"))
                .when(tournamentService).createTournament(any());

        var result = mockMvc.perform(validPost().param("questionIds", "", "abc", "3"))
                .andExpect(redirectedUrl("/admin/tournaments/new"))
                .andReturn();

        TournamentForm form = (TournamentForm) result.getFlashMap().get("tournamentForm");
        assertEquals(List.of("", "abc", "3"), form.getQuestionIds());
    }

    @Test
    void 制限時間と更新停止に数字でない値を入れてもformに入りserviceへ渡る() throws Exception {
        mockMvc.perform(post("/admin/tournaments")
                        .with(user(loginUser(2, false, true)))
                        .with(csrf())
                        .param("timeLimit", "a")
                        .param("stopRemainingTime", "b"))
                .andExpect(redirectedUrl("/admin/tournaments"));

        ArgumentCaptor<TournamentForm> captor = ArgumentCaptor.forClass(TournamentForm.class);
        verify(tournamentService).createTournament(captor.capture());
        assertEquals("a", captor.getValue().getTimeLimit());
        assertEquals("b", captor.getValue().getStopRemainingTime());
    }

    private static final String NOT_FOUND_MESSAGE = "大会が見つかりません";
    private static final String NOT_EDITABLE_MESSAGE = "編集できるのは下書きの大会だけです";

    private MockHttpServletRequestBuilder validUpdate() {
        return post("/admin/tournaments/7")
                .with(user(loginUser(2, false, true)))
                .with(csrf())
                .param("name", "春の大会")
                .param("date", "2099-04-01T10:00")
                .param("timeLimit", "120")
                .param("description", "概要")
                .param("url", "spring-2099")
                .param("stopRemainingTime", "30");
    }

    @Test
    void 大会運営で一覧を開くとtournamentsとloginUserが入る() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        when(userService.toViewModel(any())).thenReturn(viewModel);
        TournamentViewModel tournament = new TournamentViewModel();
        tournament.setId(7);
        when(tournamentService.getTournaments(null)).thenReturn(List.of(tournament));

        mockMvc.perform(get("/admin/tournaments").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tournament-list"))
                .andExpect(model().attribute("tournaments", List.of(tournament)))
                .andExpect(model().attribute("loginUser", viewModel));
    }

    private TournamentViewModel listItem(int id, String name, String statusLabel, boolean editable) {
        TournamentViewModel item = new TournamentViewModel();
        item.setId(id);
        item.setName(name);
        item.setStartAtText("2099/04/01 10:00");
        item.setStatusLabel(statusLabel);
        item.setEditable(editable);
        return item;
    }

    @Test
    void 一覧は下書きの大会にだけ編集を出す() throws Exception {
        when(tournamentService.getTournaments(null)).thenReturn(List.of(
                listItem(7, "春の大会<b>", "下書き", true), listItem(8, "夏の大会", "公開済み", false)));

        mockMvc.perform(get("/admin/tournaments").with(user(loginUser(2, false, true))))
                .andExpect(content().string(containsString("春の大会&lt;b&gt;")))
                .andExpect(content().string(containsString("2099/04/01 10:00")))
                .andExpect(content().string(containsString("href=\"/admin/tournaments/new\"")))
                .andExpect(content().string(containsString("href=\"/admin/tournaments/7\"")))
                .andExpect(content().string(containsString("href=\"/admin/tournaments/8\"")))
                .andExpect(content().string(containsString("href=\"/admin/tournaments/7/edit\"")))
                .andExpect(content().string(not(containsString("href=\"/admin/tournaments/8/edit\""))));
    }

    @Test
    void 状態で絞り込むと選んだ状態が選択されたままになる() throws Exception {
        when(tournamentService.getTournaments("ended")).thenReturn(List.of());

        mockMvc.perform(get("/admin/tournaments").param("status", "ended").with(user(loginUser(2, false, true))))
                .andExpect(content().string(containsString("<option value=\"ended\" selected=\"selected\">")))
                .andExpect(content().string(containsString("大会はありません")));
    }

    @Test
    void 一覧は成功とエラーの文言を出す() throws Exception {
        mockMvc.perform(get("/admin/tournaments").with(user(loginUser(2, false, true)))
                        .flashAttr("successMessage", "大会を公開しました")
                        .flashAttr("errorMessage", "大会が見つかりません"))
                .andExpect(content().string(containsString("大会を公開しました")))
                .andExpect(content().string(containsString("大会が見つかりません")));
    }

    @Test
    void 管理者でも一覧を開ける() throws Exception {
        mockMvc.perform(get("/admin/tournaments").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk());
    }

    @Test
    void 利用者で一覧と編集画面と更新は403() throws Exception {
        mockMvc.perform(get("/admin/tournaments").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/tournaments/7/edit").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/tournaments/7").with(user(loginUser(3, false, false))).with(csrf())
                        .param("name", "春の大会"))
                .andExpect(status().isForbidden());

        verify(tournamentService, never()).updateTournament(anyInt(), any());
    }

    private AdminTournamentDetailViewModel detail(String statusLabel) {
        TournamentQuestionViewModel question = new TournamentQuestionViewModel();
        question.setNumber(1);
        question.setName("二分探索<b>");
        question.setDifficultyName("中級");
        question.setDifficultyClass("intermediate");
        AdminTournamentDetailViewModel detail = new AdminTournamentDetailViewModel();
        detail.setId(7);
        detail.setName("春の大会");
        detail.setStatusLabel(statusLabel);
        detail.setPeriodText("2099/04/01(水) 10:00～12:00");
        detail.setTimeLimit(120);
        detail.setDescription("概要<script>");
        detail.setUrl("spring-2099");
        detail.setEntryUrl("https://contests.example.com/programmingContests/spring-2099");
        detail.setQuestions(List.of(question));
        detail.setStopText("しない");
        detail.setParticipantCount(4);
        return detail;
    }

    private String detailHtml(AdminTournamentDetailViewModel detail) throws Exception {
        when(tournamentService.getAdminDetail(7)).thenReturn(detail);
        return mockMvc.perform(get("/admin/tournaments/7").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tournament-detail"))
                .andReturn().getResponse().getContentAsString();
    }

    private static final String PUBLISH_ACTION = "action=\"/admin/tournaments/7/publish\"";
    private static final String START_ACTION = "action=\"/admin/tournaments/7/start\"";
    private static final String EDIT_ACTION = "action=\"/admin/tournaments/7/edit\"";
    private static final String PARTICIPANTS_LINK = "href=\"/admin/tournaments/7/participants\"";
    private static final String HISTORY_ACTION = "action=\"/admin/history/spring-2099\"";

    @Test
    void 下書きの大会詳細は内容と公開と編集を出す() throws Exception {
        String html = detailHtml(detail("下書き"));

        assertTrue(html.contains("春の大会"));
        assertTrue(html.contains("2099/04/01(水) 10:00～12:00"));
        assertTrue(html.contains("120分"));
        assertTrue(html.contains("概要&lt;script&gt;"));
        assertTrue(html.contains("https://contests.example.com/programmingContests/spring-2099"));
        assertTrue(html.contains("二分探索&lt;b&gt;"));
        assertTrue(html.contains("利用者全員に通知メールを送ります"));
        assertTrue(html.contains(PUBLISH_ACTION));
        assertTrue(html.contains(EDIT_ACTION));
        assertFalse(html.contains(START_ACTION));
        assertFalse(html.contains(PARTICIPANTS_LINK));
        assertFalse(html.contains(HISTORY_ACTION));
    }

    @Test
    void 公開済みの大会詳細は開始日時を過ぎると開始できる() throws Exception {
        AdminTournamentDetailViewModel detail = detail("公開済み");
        String before = detailHtml(detail);
        assertTrue(before.contains("開始日時になると開始できます"));
        assertTrue(before.contains("disabled"));
        assertFalse(before.contains(START_ACTION));
        assertFalse(before.contains(PUBLISH_ACTION));
        assertFalse(before.contains(EDIT_ACTION));
        assertTrue(before.contains(PARTICIPANTS_LINK));
        assertTrue(before.contains("エントリー4人"));

        detail.setStartable(true);
        String after = detailHtml(detail);
        assertTrue(after.contains(START_ACTION));
        assertFalse(after.contains("開始日時になると開始できます"));
    }

    @Test
    void 開催中の大会詳細は残り時間を出し終了なら大会履歴詳細へ進める() throws Exception {
        AdminTournamentDetailViewModel ongoing = detail("開催中");
        ongoing.setRemainingText("残り約45分");
        String html = detailHtml(ongoing);
        assertTrue(html.contains("残り約45分"));
        assertFalse(html.contains(START_ACTION));
        assertFalse(html.contains(HISTORY_ACTION));

        String ended = detailHtml(detail("終了"));
        assertTrue(ended.contains(HISTORY_ACTION));
        assertTrue(ended.contains(PARTICIPANTS_LINK));
        assertFalse(ended.contains(START_ACTION));
    }

    @Test
    void スコアボードへのリンクは開催中と終了の大会にだけ出す() throws Exception {
        String link = "href=\"/admin/tournaments/7/scoreboard\"";

        assertFalse(detailHtml(detail("下書き")).contains(link));
        assertFalse(detailHtml(detail("公開済み")).contains(link));
        assertTrue(detailHtml(detail("開催中")).contains(link));
        assertTrue(detailHtml(detail("終了")).contains(link));
    }

    private static RankingViewModel ranking(int rank, String userName, String scoreText) {
        RankingViewModel ranking = new RankingViewModel();
        ranking.setRank(rank);
        ranking.setUserName(userName);
        ranking.setScoreText(scoreText);
        ranking.setCrown(rank == 1);
        return ranking;
    }

    private String scoreboardHtml(boolean autoUpdating, long remainingSeconds, List<RankingViewModel> rankings)
            throws Exception {
        ScoreboardViewModel scoreboard = new ScoreboardViewModel();
        scoreboard.setTournamentId(7);
        scoreboard.setTournamentName("春の大会");
        scoreboard.setRemainingSeconds(remainingSeconds);
        scoreboard.setAutoUpdating(autoUpdating);
        scoreboard.setStatusLabel("状態の見出し");
        scoreboard.setStatusText("状態の説明");
        scoreboard.setRankings(rankings);
        when(rankingService.getScoreboard(7)).thenReturn(scoreboard);
        return mockMvc.perform(get("/admin/tournaments/7/scoreboard").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/scoreboard"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void スコアボードに状態と残り時間と順位を出す() throws Exception {
        String html = scoreboardHtml(true, 4350,
                List.of(ranking(1, "太郎<b>", "1,400"), ranking(3, "花子", "950.5"), ranking(4, "次郎", "0")));
        // 自動更新用のひな形にも同じ文言と画像があるので、表の中だけを確かめる
        String rows = html.substring(html.indexOf("id=\"rankingRows\""), html.indexOf("</tbody>"));

        assertTrue(html.contains("href=\"/css/admin/scoreboard.css\""));
        assertTrue(html.contains("春の大会"));
        assertTrue(html.contains("01:12:30"));
        assertFalse(html.contains("scoreboard__remaining-time--ending"));
        assertTrue(html.contains("scoreboard__status--active"));
        assertFalse(html.contains("scoreboard__status--stopped"));
        assertTrue(html.contains("状態の見出し"));
        assertTrue(html.contains("状態の説明"));
        assertTrue(html.contains("太郎&lt;b&gt;"));
        assertTrue(html.contains("950.5"));
        assertTrue(rows.contains("src=\"/images/gold_trophy.png\""));
        assertTrue(html.contains("data-api-url=\"/api/admin/tournaments/7/scoreboard\""));
        assertTrue(html.contains("data-result-published=\"false\""));
        assertTrue(html.contains("scoreboard__row--1"));
        assertTrue(html.contains("scoreboard__row--3"));
        assertFalse(html.contains("scoreboard__row--4"));
        assertFalse(rows.contains("まだ順位はありません。"));
    }

    @Test
    void 停止中で残り5分以下のスコアボード() throws Exception {
        String html = scoreboardHtml(false, 300, List.of());

        assertTrue(html.contains("00:05:00"));
        assertTrue(html.contains("scoreboard__remaining-time--ending"));
        assertTrue(html.contains("scoreboard__status--stopped"));
        assertFalse(html.contains("scoreboard__status--active"));
        assertTrue(html.substring(0, html.indexOf("</tbody>")).contains("まだ順位はありません。"));
        assertFalse(scoreboardHtml(true, 301, List.of()).contains("scoreboard__remaining-time--ending"));
    }

    @Test
    void 公開を待つ注記は結果を公開したら隠す() throws Exception {
        assertFalse(scoreboardHtml(true, 600, List.of()).contains("hidden=\"hidden\""));

        ScoreboardViewModel published = new ScoreboardViewModel();
        published.setResultPublished(true);
        published.setRankings(List.of());
        when(rankingService.getScoreboard(7)).thenReturn(published);
        mockMvc.perform(get("/admin/tournaments/7/scoreboard").with(user(loginUser(2, false, true))))
                .andExpect(content().string(containsString("id=\"resultNote\" hidden=\"hidden\"")))
                .andExpect(content().string(containsString("data-result-published=\"true\"")));
    }

    @Test
    void スコアボードを開けなければ一覧へ戻し利用者は403() throws Exception {
        when(rankingService.getScoreboard(7))
                .thenThrow(new ScoreboardNotAvailableException("スコアボードは大会の開始後に開けます"));

        mockMvc.perform(get("/admin/tournaments/7/scoreboard").with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", "スコアボードは大会の開始後に開けます"));
        mockMvc.perform(get("/admin/tournaments/7/scoreboard").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void 大会詳細で大会がなければ一覧へ戻す() throws Exception {
        when(tournamentService.getAdminDetail(7)).thenThrow(new TournamentNotFoundException(NOT_FOUND_MESSAGE));

        mockMvc.perform(get("/admin/tournaments/7").with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_FOUND_MESSAGE));
    }

    @Test
    void 管理者は大会詳細を開け利用者は403() throws Exception {
        when(tournamentService.getAdminDetail(7)).thenReturn(detail("下書き"));

        mockMvc.perform(get("/admin/tournaments/7").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/tournaments/7").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void 編集画面を開くとformと選択肢とtournamentIdとloginUserが入る() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        when(userService.toViewModel(any())).thenReturn(viewModel);
        TournamentForm form = filledForm();
        when(tournamentService.getEditForm(7)).thenReturn(form);
        QuestionViewModel option = new QuestionViewModel();
        option.setId(3);
        when(tournamentService.getQuestionOptions()).thenReturn(List.of(option));

        mockMvc.perform(get("/admin/tournaments/7/edit").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tournament-form"))
                .andExpect(model().attribute("tournamentForm", form))
                .andExpect(model().attribute("questionOptions", List.of(option)))
                .andExpect(model().attribute("tournamentId", 7))
                .andExpect(model().attribute("loginUser", viewModel));
    }

    @Test
    void エラーのあと編集画面を開くとフラッシュのフォームが使われる() throws Exception {
        TournamentForm flashForm = filledForm();
        flashForm.setName("直している途中");
        when(tournamentService.getEditForm(7)).thenReturn(filledForm());

        mockMvc.perform(get("/admin/tournaments/7/edit").with(user(loginUser(2, false, true)))
                        .flashAttr("tournamentForm", flashForm))
                .andExpect(status().isOk())
                .andExpect(model().attribute("tournamentForm", flashForm));
    }

    @Test
    void 編集画面で大会がなければ一覧へ戻しerrorMessageを渡す() throws Exception {
        when(tournamentService.getEditForm(7)).thenThrow(new TournamentNotFoundException(NOT_FOUND_MESSAGE));

        mockMvc.perform(get("/admin/tournaments/7/edit").with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_FOUND_MESSAGE));
    }

    @Test
    void 下書きでない大会の編集画面は一覧へ戻しerrorMessageを渡す() throws Exception {
        when(tournamentService.getEditForm(7)).thenThrow(new TournamentNotEditableException(NOT_EDITABLE_MESSAGE));

        mockMvc.perform(get("/admin/tournaments/7/edit").with(user(loginUser(2, false, true)))
                        .flashAttr("tournamentForm", filledForm()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_EDITABLE_MESSAGE));
    }

    @Test
    void 更新すると一覧へリダイレクトしsuccessMessageを渡す() throws Exception {
        mockMvc.perform(validUpdate())
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("successMessage", "大会を更新しました"));

        ArgumentCaptor<TournamentForm> captor = ArgumentCaptor.forClass(TournamentForm.class);
        verify(tournamentService).updateTournament(eq(7), captor.capture());
        assertFilledForm(captor.getValue());
    }

    @Test
    void 更新で入力エラーなら編集画面へ戻し入力値とエラーを渡す() throws Exception {
        doThrow(new InvalidTournamentInputException("大会名を入力してください"))
                .when(tournamentService).updateTournament(anyInt(), any());

        var result = mockMvc.perform(validUpdate())
                .andExpect(redirectedUrl("/admin/tournaments/7/edit"))
                .andExpect(flash().attribute("errorMessage", "大会名を入力してください"))
                .andReturn();

        assertFilledForm((TournamentForm) result.getFlashMap().get("tournamentForm"));
    }

    @Test
    void 更新でURLが重複したら編集画面へ戻し入力値と文言を渡す() throws Exception {
        doThrow(new DuplicateTournamentUrlException(DUPLICATE_MESSAGE))
                .when(tournamentService).updateTournament(anyInt(), any());

        var result = mockMvc.perform(validUpdate())
                .andExpect(redirectedUrl("/admin/tournaments/7/edit"))
                .andExpect(flash().attribute("errorMessage", DUPLICATE_MESSAGE))
                .andReturn();

        assertFilledForm((TournamentForm) result.getFlashMap().get("tournamentForm"));
    }

    @Test
    void 下書きでない大会を更新すると一覧へ戻しerrorMessageを渡す() throws Exception {
        doThrow(new TournamentNotEditableException(NOT_EDITABLE_MESSAGE))
                .when(tournamentService).updateTournament(anyInt(), any());

        mockMvc.perform(validUpdate())
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_EDITABLE_MESSAGE));
    }

    @Test
    void 存在しない大会を更新すると一覧へ戻しerrorMessageを渡す() throws Exception {
        doThrow(new TournamentNotFoundException(NOT_FOUND_MESSAGE))
                .when(tournamentService).updateTournament(anyInt(), any());

        mockMvc.perform(validUpdate())
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_FOUND_MESSAGE));
    }

    private ParticipantPageViewModel participantPage(int currentPage, int totalPages, List<Integer> pageNumbers) {
        ParticipantPageViewModel page = new ParticipantPageViewModel();
        page.setTournamentId(10);
        page.setTournamentName("春の大会");
        page.setTotalCount(80);
        page.setParticipants(List.of());
        page.setCurrentPage(currentPage);
        page.setTotalPages(totalPages);
        page.setPageNumbers(pageNumbers);
        return page;
    }

    private ParticipantViewModel participant(String name) {
        ParticipantViewModel participant = new ParticipantViewModel();
        participant.setNo(33);
        participant.setName(name);
        participant.setMail("hanako@example.com");
        participant.setEnteredAtText("11/04 9:11");
        return participant;
    }

    // 大会運営で参加者一覧を開いて、画面の HTML を返す
    private String participantHtml(ParticipantPageViewModel page) throws Exception {
        UserViewModel header = new UserViewModel();
        header.setName("太郎");
        header.setRole("ORGANIZER");
        header.setRoleLabel("大会運営");
        when(userService.toViewModel(any())).thenReturn(header);
        when(entryUserService.getParticipantPage(10, page.getCurrentPage())).thenReturn(page);

        return mockMvc.perform(get("/admin/tournaments/10/participants")
                        .param("page", String.valueOf(page.getCurrentPage()))
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/participant-list"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void 参加者一覧を表示する() throws Exception {
        ParticipantPageViewModel page = participantPage(5, 10, List.of(4, 5, 6));
        page.setParticipants(List.of(participant("花子")));

        String html = participantHtml(page);

        for (String expected : List.of(">春の大会</h1>", ">80</span>", ">33</td>", ">花子</td>",
                ">hanako@example.com</td>", ">11/04 9:11</td>", "href=\"/admin/tournaments/10\"",
                "href=\"/admin/tournaments/10/participants?page=4\"",
                "href=\"/admin/tournaments/10/participants?page=6\"", ">前へ</a>", ">次へ</a>")) {
            assertTrue(html.contains(expected), expected);
        }
        assertEquals(1, StringUtils.countOccurrencesOf(html, "class=\"participant__row\""));
        assertEquals(1, StringUtils.countOccurrencesOf(html, "aria-current=\"page\""));
        assertEquals(2, StringUtils.countOccurrencesOf(html, "class=\"participant__ellipsis\""));
    }

    @Test
    void pageを省略すると1ページ目になる() throws Exception {
        UserViewModel header = new UserViewModel();
        header.setRole("ADMIN");
        when(userService.toViewModel(any())).thenReturn(header);
        when(entryUserService.getParticipantPage(10, 1)).thenReturn(participantPage(1, 1, List.of(1)));

        mockMvc.perform(get("/admin/tournaments/10/participants").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk());

        verify(entryUserService).getParticipantPage(10, 1);
    }

    @Test
    void 最初のページには前へがなく最後のページには次へがない() throws Exception {
        String first = participantHtml(participantPage(1, 10, List.of(1, 2, 3)));
        String last = participantHtml(participantPage(10, 10, List.of(8, 9, 10)));

        assertFalse(first.contains("前へ"));
        assertTrue(first.contains(">次へ</a>"));
        assertTrue(last.contains(">前へ</a>"));
        assertFalse(last.contains("次へ"));
        assertEquals(1, StringUtils.countOccurrencesOf(first, "class=\"participant__ellipsis\""));
        assertEquals(1, StringUtils.countOccurrencesOf(last, "class=\"participant__ellipsis\""));
    }

    @Test
    void 一ページに収まるならページ送りを出さない() throws Exception {
        ParticipantPageViewModel page = participantPage(1, 1, List.of(1));
        page.setTotalCount(0);

        String html = participantHtml(page);

        assertTrue(html.contains(">0</span>"));
        assertFalse(html.contains("participant__pagination"));
        assertFalse(html.contains("山田 太郎"));
    }

    @Test
    void ユーザー名のタグは文字として出す() throws Exception {
        ParticipantPageViewModel page = participantPage(1, 1, List.of(1));
        page.setParticipants(List.of(participant("<b>花子</b>")));

        String html = participantHtml(page);

        assertTrue(html.contains("&lt;b&gt;花子"));
        assertFalse(html.contains("<b>花子"));
    }

    @Test
    void 参加者一覧の大会がなければ一覧へ戻す() throws Exception {
        when(entryUserService.getParticipantPage(10, 1))
                .thenThrow(new TournamentNotFoundException("大会が見つかりません"));

        mockMvc.perform(get("/admin/tournaments/10/participants").with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", "大会が見つかりません"));
    }

    @Test
    void 参加者一覧のpageが数字でなければ400() throws Exception {
        mockMvc.perform(get("/admin/tournaments/10/participants").param("page", "abc")
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 利用者は参加者一覧を開けない() throws Exception {
        mockMvc.perform(get("/admin/tournaments/10/participants").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void 公開すると一覧へ戻しsuccessMessageを渡す() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/publish").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("successMessage", "大会を公開しました"));

        verify(tournamentService).publishTournament(10);
    }

    @Test
    void 管理者も公開できる() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/publish").with(user(loginUser(1, true, false))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"));

        verify(tournamentService).publishTournament(10);
    }

    @Test
    void 公開できない大会なら一覧へ戻しerrorMessageを渡す() throws Exception {
        String message = "出題する問題がない大会は公開できません";
        doThrow(new TournamentNotPublishableException(message)).when(tournamentService).publishTournament(10);

        mockMvc.perform(post("/admin/tournaments/10/publish").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    @Test
    void 公開で大会がなければ一覧へ戻しerrorMessageを渡す() throws Exception {
        doThrow(new TournamentNotFoundException(NOT_FOUND_MESSAGE)).when(tournamentService).publishTournament(10);

        mockMvc.perform(post("/admin/tournaments/10/publish").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_FOUND_MESSAGE));
    }

    @Test
    void 利用者は公開できない() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/publish").with(user(loginUser(3, false, false))).with(csrf()))
                .andExpect(status().isForbidden());

        verify(tournamentService, never()).publishTournament(anyInt());
    }

    @Test
    void CSRFトークンがなければ公開できない() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/publish").with(user(loginUser(2, false, true))))
                .andExpect(status().isForbidden());

        verify(tournamentService, never()).publishTournament(anyInt());
    }

    @Test
    void 開始すると一覧へ戻しsuccessMessageを渡す() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/start").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("successMessage", "大会を開始しました"));

        verify(tournamentService).startTournament(10);
    }

    @Test
    void 管理者も開始できる() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/start").with(user(loginUser(1, true, false))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"));

        verify(tournamentService).startTournament(10);
    }

    @Test
    void 開始できない大会なら一覧へ戻しerrorMessageを渡す() throws Exception {
        String message = "開始日時より前には開始できません";
        doThrow(new TournamentNotStartableException(message)).when(tournamentService).startTournament(10);

        mockMvc.perform(post("/admin/tournaments/10/start").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    @Test
    void 開始で大会がなければ一覧へ戻しerrorMessageを渡す() throws Exception {
        doThrow(new TournamentNotFoundException(NOT_FOUND_MESSAGE)).when(tournamentService).startTournament(10);

        mockMvc.perform(post("/admin/tournaments/10/start").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/tournaments"))
                .andExpect(flash().attribute("errorMessage", NOT_FOUND_MESSAGE));
    }

    @Test
    void 利用者は開始できない() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/start").with(user(loginUser(3, false, false))).with(csrf()))
                .andExpect(status().isForbidden());

        verify(tournamentService, never()).startTournament(anyInt());
    }

    @Test
    void CSRFトークンがなければ開始できない() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/start").with(user(loginUser(2, false, true))))
                .andExpect(status().isForbidden());

        verify(tournamentService, never()).startTournament(anyInt());
    }

    @Test
    void 結果を公開すると大会履歴詳細へ戻しsuccessMessageを渡す() throws Exception {
        when(rankingService.publishResult(10)).thenReturn("spring");

        mockMvc.perform(post("/admin/tournaments/10/results/publish").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/history/spring"))
                .andExpect(flash().attribute("successMessage", "結果を公開しました"));

        verify(rankingService).publishResult(10);
    }

    @Test
    void 結果を公開できなければ大会履歴詳細へ戻しerrorMessageを渡す() throws Exception {
        String message = "結果はすでに公開されています";
        doThrow(new TournamentResultNotPublishableException(message, "spring")).when(rankingService).publishResult(10);

        mockMvc.perform(post("/admin/tournaments/10/results/publish").with(user(loginUser(2, false, true))).with(csrf()))
                .andExpect(redirectedUrl("/admin/history/spring"))
                .andExpect(flash().attribute("errorMessage", message));
    }

    @Test
    void 管理者と利用者は結果を公開できない() throws Exception {
        mockMvc.perform(post("/admin/tournaments/10/results/publish").with(user(loginUser(1, true, false))).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/tournaments/10/results/publish").with(user(loginUser(3, false, false))).with(csrf()))
                .andExpect(status().isForbidden());

        verify(rankingService, never()).publishResult(anyInt());
    }
}
