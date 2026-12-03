package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminUserController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class AdminUserControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void list_addsLoginUser() throws Exception {
        User admin = new User();
        admin.setId(1);
        admin.setMail("admin@example.com");
        admin.setName("太郎");
        admin.setPassword("hash");
        admin.setAdmin(true);

        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        viewModel.setRole("ADMIN");
        viewModel.setRoleLabel("管理者");
        when(userService.toViewModel(any())).thenReturn(viewModel);
        List<User> users = List.of(admin);
        when(userService.getAllUsers()).thenReturn(users);

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/user-management"))
                .andExpect(model().attribute("loginUser", viewModel))
                .andExpect(model().attribute("users", users));

        verify(userService).toViewModel(argThat(u -> u != null && u.getId() == 1));
    }
}
