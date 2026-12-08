package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.DuplicateTournamentUrlException;
import com.example.programmingcontests.exception.InvalidTournamentInputException;
import com.example.programmingcontests.exception.handler.DuplicateTournamentUrlExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidTournamentInputExceptionHandler;
import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.TournamentService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.QuestionViewModel;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminTournamentController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, InvalidTournamentInputExceptionHandler.class,
        DuplicateTournamentUrlExceptionHandler.class})
class AdminTournamentControllerTest {
    private static final String DUPLICATE_MESSAGE =
            "このURLはすでにほかの大会で使われています。別のURLにするか、空欄にすると自動で決まります";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TournamentService tournamentService;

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
}
