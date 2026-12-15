package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.GradingResultNotFoundException;
import com.example.programmingcontests.exception.handler.GradingResultNotFoundExceptionHandler;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.AnswerGradingService;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.viewmodel.GradingResultViewModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserGradingResultApiController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, GradingResultNotFoundExceptionHandler.class})
class UserGradingResultApiControllerTest {
    private static final String URL = "/api/programmingContests/spring/problems/3/result";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnswerGradingService answerGradingService;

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

    @Test
    void 自分の採点結果を返す() throws Exception {
        when(answerGradingService.getGradingResult("spring", 3, 7)).thenReturn(
                new GradingResultViewModel(true, 2, 5, new BigDecimal("49.5")));

        mockMvc.perform(get(URL).with(user(loginUser(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.correctCount").value(2))
                .andExpect(jsonPath("$.testcaseCount").value(5))
                .andExpect(jsonPath("$.score").value(49.5));
    }

    @Test
    void 採点結果がなければ404() throws Exception {
        when(answerGradingService.getGradingResult("spring", 3, 7))
                .thenThrow(new GradingResultNotFoundException("採点結果が見つかりません"));

        mockMvc.perform(get(URL).with(user(loginUser(false))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("採点結果が見つかりません"));
    }

    @Test
    void 利用者でなければ使えない() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(URL).with(user(loginUser(true)))).andExpect(status().isForbidden());

        verifyNoInteractions(answerGradingService);
    }
}
