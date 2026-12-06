package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.InvalidRoleException;
import com.example.programmingcontests.exception.SelfRoleChangeException;
import com.example.programmingcontests.exception.UserNotFoundException;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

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
        List<UserViewModel> users = List.of(viewModel);
        when(userService.getAllUserViewModels(1)).thenReturn(users);

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/user-management"))
                .andExpect(model().attribute("loginUser", viewModel))
                .andExpect(model().attribute("users", users));

        verify(userService).toViewModel(argThat(u -> u != null && u.getId() == 1));
    }

    private User admin() {
        User admin = new User();
        admin.setId(1);
        admin.setMail("admin@example.com");
        admin.setName("太郎");
        admin.setPassword("hash");
        admin.setAdmin(true);
        return admin;
    }

    @Test
    void ロールを変更すると一覧へリダイレクトする() throws Exception {
        mockMvc.perform(post("/admin/users/2/role").param("role", "organizer").with(csrf())
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        verify(userService).changeRole(eq(2), argThat(f -> "organizer".equals(f.getRole())), eq(1));
    }

    @Test
    void 不正なロールなら一覧へ戻りエラーを渡す() throws Exception {
        doThrow(new InvalidRoleException("ロールの値が正しくありません。"))
                .when(userService).changeRole(anyInt(), any(), anyInt());

        mockMvc.perform(post("/admin/users/2/role").param("role", "x").with(csrf())
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("errorMessage", "ロールの値が正しくありません。"));
    }

    @Test
    void 自分自身を変えようとすると一覧へ戻りエラーを渡す() throws Exception {
        doThrow(new SelfRoleChangeException("自分自身のロールは変更できません。"))
                .when(userService).changeRole(anyInt(), any(), anyInt());

        mockMvc.perform(post("/admin/users/1/role").param("role", "user").with(csrf())
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("errorMessage", "自分自身のロールは変更できません。"));
    }

    @Test
    void 存在しないユーザーならRefererへ戻りエラーを渡す() throws Exception {
        doThrow(new UserNotFoundException("ユーザーが見つかりません。"))
                .when(userService).changeRole(anyInt(), any(), anyInt());

        mockMvc.perform(post("/admin/users/99/role").param("role", "user").with(csrf())
                        .header("Referer", "http://localhost/admin/users")
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("errorMessage", "ユーザーが見つかりません。"));
    }

    @Test
    void 大会運営がPOSTすると403() throws Exception {
        User organizer = new User();
        organizer.setId(3);
        organizer.setMail("org@example.com");
        organizer.setName("運営");
        organizer.setPassword("hash");
        organizer.setOrganizer(true);

        mockMvc.perform(post("/admin/users/2/role").param("role", "user").with(csrf())
                        .with(user(new LoginUserDetails(organizer))))
                .andExpect(status().isForbidden());

        verify(userService, never()).changeRole(anyInt(), any(), anyInt());
    }

    @Test
    void CSRFトークンがないと403() throws Exception {
        mockMvc.perform(post("/admin/users/2/role").param("role", "user")
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(status().isForbidden());

        verify(userService, never()).changeRole(anyInt(), any(), anyInt());
    }

    @Test
    void 未ログインでPOSTするとログイン画面へリダイレクトする() throws Exception {
        mockMvc.perform(post("/admin/users/2/role").param("role", "user").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(result -> assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login")));
    }

    private UserViewModel viewModel(int id, String mail, String name, String role, String roleLabel, boolean self) {
        UserViewModel vm = new UserViewModel();
        vm.setId(id);
        vm.setMail(mail);
        vm.setName(name);
        vm.setRole(role);
        vm.setRoleLabel(roleLabel);
        vm.setSelf(self);
        return vm;
    }

    @Test
    void 一覧に各ユーザーとロール変更フォームが出る() throws Exception {
        UserViewModel me = viewModel(1, "admin@example.com", "太郎", "ADMIN", "管理者", true);
        UserViewModel other = viewModel(2, "h@example.com", "花子", "ORGANIZER", "大会運営", false);
        when(userService.toViewModel(any())).thenReturn(me);
        when(userService.getAllUserViewModels(1)).thenReturn(List.of(me, other));

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin()))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("花子")))
                .andExpect(content().string(containsString("h@example.com")))
                .andExpect(content().string(containsString("action=\"/admin/users/2/role\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("空条 承太郎"))))
                .andExpect(content().string(not(containsString("花京 院典明"))))
                .andExpect(content().string(containsString("あなた")))
                .andExpect(content().string(containsString("自分自身のロールは変更できません。")))
                .andExpect(content().string(not(containsString("action=\"/admin/users/1/role\""))));
    }

    @Test
    void ロール変更フォームに今のロールが選ばれバッジのクラスが付く() throws Exception {
        UserViewModel me = viewModel(1, "admin@example.com", "太郎", "ADMIN", "管理者", true);
        UserViewModel organizer = viewModel(2, "h@example.com", "花子", "ORGANIZER", "大会運営", false);
        UserViewModel user = viewModel(3, "j@example.com", "次郎", "USER", "利用者", false);
        when(userService.toViewModel(any())).thenReturn(me);
        when(userService.getAllUserViewModels(1)).thenReturn(List.of(me, organizer, user));

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin()))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"role\"")))
                .andExpect(content().string(containsString("value=\"organizer\" selected=\"selected\"")))
                .andExpect(content().string(containsString("value=\"user\" selected=\"selected\"")))
                .andExpect(content().string(containsString("role-badge role-badge--organizer")))
                .andExpect(content().string(containsString("role-badge role-badge--admin")));
    }

    @Test
    void エラーの文言が表示される() throws Exception {
        UserViewModel me = viewModel(1, "admin@example.com", "太郎", "ADMIN", "管理者", true);
        when(userService.toViewModel(any())).thenReturn(me);
        when(userService.getAllUserViewModels(1)).thenReturn(List.of(me));

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin())))
                        .flashAttr("errorMessage", "自分自身のロールは変更できません。"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(containsString("自分自身のロールは変更できません。")));

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin()))))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("role=\"alert\""))));
    }
}
