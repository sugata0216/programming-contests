package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidSubmissionInputException;
import com.example.programmingcontests.exception.QuestionAlreadySubmittedException;
import com.example.programmingcontests.exception.SubmissionClosedException;
import com.example.programmingcontests.exception.SubmissionQuestionNotFoundException;
import com.example.programmingcontests.exception.handler.InvalidSubmissionInputExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionAlreadySubmittedExceptionHandler;
import com.example.programmingcontests.exception.handler.SubmissionClosedExceptionHandler;
import com.example.programmingcontests.exception.handler.SubmissionQuestionNotFoundExceptionHandler;
import com.example.programmingcontests.form.QuestionRunForm;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.QuestionSubmissionService;
import com.example.programmingcontests.viewmodel.QuestionSubmissionViewModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserQuestionSubmissionApiController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, InvalidSubmissionInputExceptionHandler.class,
        SubmissionQuestionNotFoundExceptionHandler.class, QuestionAlreadySubmittedExceptionHandler.class,
        SubmissionClosedExceptionHandler.class})
class UserQuestionSubmissionApiControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionSubmissionService questionSubmissionService;

    @MockitoBean
    private UserRepository userRepository;

    private LoginUserDetails loginUser(boolean isOrganizer) {
        User user = new User();
        user.setId(7);
        user.setMail("user7@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setOrganizer(isOrganizer);
        return new LoginUserDetails(user);
    }

    private MockHttpServletRequestBuilder submission() {
        return post("/api/programmingContests/spring/problems/3/submission")
                .contentType(MediaType.APPLICATION_JSON).content("{\"languageId\":1,\"sourceCode\":\"print(1)\"}");
    }

    private void assertError(RuntimeException e, int status) throws Exception {
        when(questionSubmissionService.submit(any(), anyInt(), anyInt(), any())).thenThrow(e);

        mockMvc.perform(submission().with(user(loginUser(false))).with(csrf()))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.message").value(e.getMessage()));
    }

    private void assertNotCalled() {
        verify(questionSubmissionService, never()).submit(any(), anyInt(), anyInt(), any());
    }

    @Test
    void 提出すると提出数を返す() throws Exception {
        QuestionRunForm form = new QuestionRunForm();
        form.setLanguageId(1);
        form.setSourceCode("print(1)");
        when(questionSubmissionService.submit(eq("spring"), eq(3), eq(7), eq(form)))
                .thenReturn(new QuestionSubmissionViewModel(2, 5));

        mockMvc.perform(submission().with(user(loginUser(false))).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submittedCount").value(2))
                .andExpect(jsonPath("$.questionCount").value(5));
    }

    @Test
    void 入力エラーは400() throws Exception {
        assertError(new InvalidSubmissionInputException("コードを入力してください"), 400);
    }

    @Test
    void 問題が見つからなければ404() throws Exception {
        assertError(new SubmissionQuestionNotFoundException("問題が見つかりません"), 404);
    }

    @Test
    void 提出済みなら409() throws Exception {
        assertError(new QuestionAlreadySubmittedException("この問題は提出済みです"), 409);
    }

    @Test
    void 受付が終了していれば409() throws Exception {
        assertError(new SubmissionClosedException("提出の受付は終了しました"), 409);
    }

    @Test
    void CSRFトークンがないか利用者でなければ403() throws Exception {
        mockMvc.perform(submission().with(user(loginUser(false)))).andExpect(status().isForbidden());
        mockMvc.perform(submission().with(user(loginUser(true))).with(csrf())).andExpect(status().isForbidden());
        assertNotCalled();
    }

    @Test
    void 未ログインなら401() throws Exception {
        mockMvc.perform(submission().with(csrf())).andExpect(status().isUnauthorized());
        assertNotCalled();
    }
}
