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
import com.example.programmingcontests.viewmodel.UserPageViewModel;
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
        UserPageViewModel page = userPage(viewModel);
        when(userService.getUserPage("", "", 1, 1)).thenReturn(page);

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/user-management"))
                .andExpect(model().attribute("loginUser", viewModel))
                .andExpect(model().attribute("userPage", page));

        verify(userService).toViewModel(argThat(u -> u != null && u.getId() == 1));
    }

    // 絞り込みなしの1ページだけの一覧
    private UserPageViewModel userPage(UserViewModel... users) {
        UserPageViewModel page = new UserPageViewModel();
        page.setUsers(List.of(users));
        page.setKeyword("");
        page.setRoleFilter("");
        page.setCurrentPage(1);
        page.setTotalPages(1);
        page.setPageNumbers(List.of(1));
        return page;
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
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("successMessage", "ロールを変更しました"));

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
        when(userService.getUserPage("", "", 1, 1)).thenReturn(userPage(me, other));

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
        when(userService.getUserPage("", "", 1, 1)).thenReturn(userPage(me, organizer, user));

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
        when(userService.getUserPage("", "", 1, 1)).thenReturn(userPage(me));

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin())))
                        .flashAttr("errorMessage", "自分自身のロールは変更できません。"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(containsString("自分自身のロールは変更できません。")));

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin()))))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("role=\"alert\""))));
    }

    @Test
    void ロールを変更すると同じ検索条件とページへ戻る() throws Exception {
        mockMvc.perform(post("/admin/users/2/role").param("role", "organizer")
                        .param("keyword", "山田&花子").param("roleFilter", "user").param("page", "2").with(csrf())
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(redirectedUrl("/admin/users?keyword=%E5%B1%B1%E7%94%B0%26%E8%8A%B1%E5%AD%90&roleFilter=user&page=2"));
    }

    @Test
    void 検索条件が検索欄とロール変更フォームとページ送りに残る() throws Exception {
        UserViewModel me = viewModel(1, "admin@example.com", "太郎", "ADMIN", "管理者", true);
        UserViewModel other = viewModel(2, "h@example.com", "花子", "USER", "利用者", false);
        other.setMailVerified(true);
        UserPageViewModel page = userPage(me, other);
        page.setKeyword("<b>a&b");
        page.setRoleFilter("user");
        page.setUserCount(21);
        page.setOrganizerCount(22);
        page.setAdminCount(23);
        page.setCurrentPage(2);
        page.setTotalPages(5);
        page.setPageNumbers(List.of(1, 2, 3));
        when(userService.toViewModel(any())).thenReturn(me);
        when(userService.getUserPage("<b>a&b", "user", 2, 1)).thenReturn(page);

        String link = "href=\"/admin/users?keyword=%3Cb%3Ea%26b&amp;roleFilter=user&amp;page=";
        mockMvc.perform(get("/admin/users").param("keyword", "<b>a&b").param("roleFilter", "user").param("page", "2")
                        .with(user(new LoginUserDetails(admin()))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"&lt;b&gt;a&amp;b\"")))
                .andExpect(content().string(not(containsString("<b>a"))))
                .andExpect(content().string(containsString("value=\"user\" selected=\"selected\">利用者")))
                .andExpect(content().string(containsString("name=\"roleFilter\" value=\"user\"")))
                .andExpect(content().string(containsString("name=\"page\" value=\"2\"")))
                .andExpect(content().string(containsString(link + "1\">前へ")))
                .andExpect(content().string(containsString(link + "2\"")))
                .andExpect(content().string(containsString("aria-current=\"page\">2</a>")))
                .andExpect(content().string(containsString(link + "3\">次へ")))
                .andExpect(content().string(containsString("…")))
                .andExpect(content().string(containsString("21人")))
                .andExpect(content().string(containsString("22人")))
                .andExpect(content().string(containsString("23人")))
                .andExpect(content().string(containsString("<td>認証済み</td>")))
                .andExpect(content().string(containsString("<td>未認証</td>")));
    }

    @Test
    void 該当者がいなければ文言を出しページ送りは出さない() throws Exception {
        UserViewModel me = viewModel(1, "admin@example.com", "太郎", "ADMIN", "管理者", true);
        when(userService.toViewModel(any())).thenReturn(me);
        when(userService.getUserPage("", "", 1, 1)).thenReturn(userPage());

        mockMvc.perform(get("/admin/users").with(user(new LoginUserDetails(admin())))
                        .flashAttr("successMessage", "ロールを変更しました"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("該当するユーザーはいません")))
                .andExpect(content().string(containsString("ロールを変更しました")))
                .andExpect(content().string(not(containsString("ページ送り"))));
    }
}
