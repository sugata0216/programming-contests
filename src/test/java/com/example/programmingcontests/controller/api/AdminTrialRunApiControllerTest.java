package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidTrialRunInputException;
import com.example.programmingcontests.exception.Judge0UnavailableException;
import com.example.programmingcontests.exception.handler.InvalidTrialRunInputExceptionHandler;
import com.example.programmingcontests.exception.handler.Judge0UnavailableExceptionHandler;
import com.example.programmingcontests.form.TrialRunForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.TrialRunService;
import com.example.programmingcontests.viewmodel.TrialRunResultViewModel;
import com.example.programmingcontests.viewmodel.TrialRunResultsViewModel;
import com.example.programmingcontests.viewmodel.TrialRunTokensViewModel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminTrialRunApiController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, InvalidTrialRunInputExceptionHandler.class,
        Judge0UnavailableExceptionHandler.class})
class AdminTrialRunApiControllerTest {
    private static final String BODY = """
            {"languageId":1,"sourceCode":"class Main {}","testcases":[{"stdin":"3 4","expectedOutput":"7"}]}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TrialRunService trialRunService;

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

    private MockHttpServletRequestBuilder postAs(LoginUserDetails loginUser) {
        return post("/api/admin/trial-runs").with(user(loginUser)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(BODY);
    }

    @Test
    void POSTはJSONを受けてトークンを返す() throws Exception {
        when(trialRunService.submit(any())).thenReturn(new TrialRunTokensViewModel(List.of("t1", "t2")));

        mockMvc.perform(postAs(loginUser(2, false, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokens[0]").value("t1"))
                .andExpect(jsonPath("$.tokens[1]").value("t2"));

        ArgumentCaptor<TrialRunForm> captor = ArgumentCaptor.forClass(TrialRunForm.class);
        verify(trialRunService).submit(captor.capture());
        TrialRunForm form = captor.getValue();
        assertEquals(1, form.getLanguageId());
        assertEquals("class Main {}", form.getSourceCode());
        assertEquals("3 4", form.getTestcases().get(0).getStdin());
        assertEquals("7", form.getTestcases().get(0).getExpectedOutput());
    }

    @Test
    void GETは結果を返す() throws Exception {
        TrialRunResultViewModel result = new TrialRunResultViewModel();
        result.setStatus("WRONG_ANSWER");
        result.setStatusLabel("不正解");
        result.setFinished(true);
        result.setTime("0.02");
        result.setStdout("8");
        when(trialRunService.getResults(List.of("a", "b"))).thenReturn(new TrialRunResultsViewModel(List.of(result)));

        mockMvc.perform(get("/api/admin/trial-runs").param("tokens", "a,b").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("WRONG_ANSWER"))
                .andExpect(jsonPath("$.results[0].statusLabel").value("不正解"))
                .andExpect(jsonPath("$.results[0].finished").value(true))
                .andExpect(jsonPath("$.results[0].time").value("0.02"))
                .andExpect(jsonPath("$.results[0].stdout").value("8"));
    }

    @Test
    void 入力エラーは400とmessage() throws Exception {
        when(trialRunService.submit(any())).thenThrow(new InvalidTrialRunInputException("言語を選んでください"));

        mockMvc.perform(postAs(loginUser(2, false, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("言語を選んでください"));
    }

    @Test
    void GETで入力エラーは400とmessage() throws Exception {
        when(trialRunService.getResults(List.of())).thenThrow(new InvalidTrialRunInputException("結果を取得できませんでした"));

        mockMvc.perform(get("/api/admin/trial-runs").with(user(loginUser(2, false, true))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("結果を取得できませんでした"));
    }

    @Test
    void Judge0につながらなければ503とmessage() throws Exception {
        when(trialRunService.submit(any())).thenThrow(new Judge0UnavailableException("x", null));

        mockMvc.perform(postAs(loginUser(2, false, true)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("実行サーバーにつながりませんでした。しばらくしてからもう一度試してください"));
    }

    @Test
    void 管理者も使える() throws Exception {
        when(trialRunService.submit(any())).thenReturn(new TrialRunTokensViewModel(List.of("t1")));

        mockMvc.perform(postAs(loginUser(1, true, false)))
                .andExpect(status().isOk());
    }

    @Test
    void 利用者は使えない() throws Exception {
        mockMvc.perform(postAs(loginUser(3, false, false)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/trial-runs").param("tokens", "a").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());

        verify(trialRunService, never()).submit(any());
        verify(trialRunService, never()).getResults(any());
    }

    @Test
    void CSRFトークンがなければPOSTは403() throws Exception {
        mockMvc.perform(post("/api/admin/trial-runs").with(user(loginUser(2, false, true)))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());

        verify(trialRunService, never()).submit(any());
    }
}
