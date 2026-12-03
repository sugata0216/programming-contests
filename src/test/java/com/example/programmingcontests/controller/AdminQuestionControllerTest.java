package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.Question;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.QuestionService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminQuestionController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class AdminQuestionControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionService questionService;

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

    private Question question(String name) {
        Question question = new Question();
        question.setName(name);
        return question;
    }

    @Test
    void 大会運営で開くと3つの一覧とloginUserが入る() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        viewModel.setRole("ORGANIZER");
        viewModel.setRoleLabel("大会運営");
        when(userService.toViewModel(any())).thenReturn(viewModel);

        List<Question> approved = List.of(question("approved"));
        List<Question> drafts = List.of(question("draft"));
        List<Question> requested = List.of(question("requested"));
        when(questionService.getApprovedQuestions()).thenReturn(approved);
        when(questionService.getDraftQuestions(any())).thenReturn(drafts);
        when(questionService.getRequestedQuestions(any())).thenReturn(requested);

        mockMvc.perform(get("/admin/questions").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-list"))
                .andExpect(model().attribute("loginUser", viewModel))
                .andExpect(model().attribute("approvedQuestions", approved))
                .andExpect(model().attribute("draftQuestions", drafts))
                .andExpect(model().attribute("requestedQuestions", requested));

        verify(userService).toViewModel(argThat(u -> u != null && u.getId() == 2));
        verify(questionService).getDraftQuestions(argThat(u -> u != null && u.getId() == 2));
        verify(questionService).getRequestedQuestions(argThat(u -> u != null && u.getId() == 2));
    }

    @Test
    void 管理者で開くと管理者のログイン情報がserviceに渡る() throws Exception {
        when(questionService.getApprovedQuestions()).thenReturn(List.of());
        when(questionService.getDraftQuestions(any())).thenReturn(List.of());
        when(questionService.getRequestedQuestions(any())).thenReturn(List.of());

        mockMvc.perform(get("/admin/questions").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-list"));

        verify(questionService).getDraftQuestions(argThat(u -> u != null && u.getId() == 1 && u.getRole().equals("ADMIN")));
        verify(questionService).getRequestedQuestions(argThat(u -> u != null && u.getId() == 1 && u.getRole().equals("ADMIN")));
    }

    @Test
    void 利用者で開くと403() throws Exception {
        mockMvc.perform(get("/admin/questions").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void 未ログインで開くとログイン画面へリダイレクトする() throws Exception {
        mockMvc.perform(get("/admin/questions"))
                .andExpect(status().is3xxRedirection())
                .andExpect(result -> assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login")));
    }
}
