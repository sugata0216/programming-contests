package com.example.programmingcontests.controller;

import com.example.programmingcontests.entity.Difficulty;
import com.example.programmingcontests.entity.Language;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.exception.InvalidQuestionEditInputException;
import com.example.programmingcontests.exception.InvalidQuestionInputException;
import com.example.programmingcontests.exception.InvalidQuestionRequestInputException;
import com.example.programmingcontests.exception.InvalidQuestionReviewInputException;
import com.example.programmingcontests.exception.QuestionAwaitingReviewException;
import com.example.programmingcontests.exception.QuestionDeleteNotAllowedException;
import com.example.programmingcontests.exception.QuestionEditNotAllowedException;
import com.example.programmingcontests.exception.QuestionImageNotFoundException;
import com.example.programmingcontests.exception.QuestionInUpcomingTournamentException;
import com.example.programmingcontests.exception.QuestionNotFoundException;
import com.example.programmingcontests.exception.QuestionRequestNotAllowedException;
import com.example.programmingcontests.exception.QuestionReviewNotAllowedException;
import com.example.programmingcontests.exception.QuestionViewNotAllowedException;
import com.example.programmingcontests.exception.RequestQuestionNotFoundException;
import com.example.programmingcontests.exception.UnreviewedQuestionRemainingException;
import com.example.programmingcontests.exception.handler.InvalidQuestionEditInputExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidQuestionInputExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidQuestionRequestInputExceptionHandler;
import com.example.programmingcontests.exception.handler.InvalidQuestionReviewInputExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionAwaitingReviewExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionDeleteNotAllowedExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionEditNotAllowedExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionImageNotFoundExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionInUpcomingTournamentExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionNotFoundExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionRequestNotAllowedExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionReviewNotAllowedExceptionHandler;
import com.example.programmingcontests.exception.handler.QuestionViewNotAllowedExceptionHandler;
import com.example.programmingcontests.exception.handler.RequestQuestionNotFoundExceptionHandler;
import com.example.programmingcontests.exception.handler.UnreviewedQuestionRemainingExceptionHandler;
import com.example.programmingcontests.form.ModelAnswerForm;
import com.example.programmingcontests.form.QuestionForm;
import com.example.programmingcontests.form.QuestionRequestForm;
import com.example.programmingcontests.form.SectionForm;
import com.example.programmingcontests.form.TestcaseForm;
import com.example.programmingcontests.service.DifficultyService;
import com.example.programmingcontests.service.LanguageService;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.QuestionService;
import com.example.programmingcontests.service.RequestService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.ModelAnswerViewModel;
import com.example.programmingcontests.viewmodel.QuestionDetailViewModel;
import com.example.programmingcontests.viewmodel.QuestionImageViewModel;
import com.example.programmingcontests.viewmodel.QuestionListItemViewModel;
import com.example.programmingcontests.viewmodel.QuestionTournamentViewModel;
import com.example.programmingcontests.viewmodel.RequestedQuestionGroupViewModel;
import com.example.programmingcontests.viewmodel.TestcaseViewModel;
import com.example.programmingcontests.viewmodel.UserViewModel;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AdminQuestionController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, QuestionImageNotFoundExceptionHandler.class,
        InvalidQuestionInputExceptionHandler.class, QuestionNotFoundExceptionHandler.class,
        QuestionDeleteNotAllowedExceptionHandler.class, QuestionInUpcomingTournamentExceptionHandler.class,
        QuestionAwaitingReviewExceptionHandler.class, InvalidQuestionRequestInputExceptionHandler.class,
        QuestionRequestNotAllowedExceptionHandler.class, QuestionReviewNotAllowedExceptionHandler.class,
        InvalidQuestionReviewInputExceptionHandler.class, RequestQuestionNotFoundExceptionHandler.class,
        UnreviewedQuestionRemainingExceptionHandler.class, QuestionEditNotAllowedExceptionHandler.class,
        InvalidQuestionEditInputExceptionHandler.class, QuestionViewNotAllowedExceptionHandler.class})
class AdminQuestionControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionService questionService;

    @MockitoBean
    private RequestService requestService;

    @MockitoBean
    private DifficultyService difficultyService;

    @MockitoBean
    private LanguageService languageService;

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

    private QuestionListItemViewModel question(String name) {
        QuestionListItemViewModel question = new QuestionListItemViewModel();
        question.setId(7);
        question.setName(name);
        return question;
    }

    private RequestedQuestionGroupViewModel group(Integer sendRequestId, int remainingCount,
                                                  QuestionListItemViewModel... questions) {
        RequestedQuestionGroupViewModel group = new RequestedQuestionGroupViewModel();
        group.setTitle("区切り");
        group.setDescription("<b>説明</b>");
        group.setSendRequestId(sendRequestId);
        group.setRemainingCount(remainingCount);
        group.setQuestions(List.of(questions));
        return group;
    }

    @Test
    void 全部を判断したリクエストにだけ送信ボタンを出す() throws Exception {
        when(userService.toViewModel(any())).thenReturn(new UserViewModel());
        when(questionService.getRequestedQuestionGroups(any())).thenReturn(List.of(
                group(20, 0, question("a"), question("b")), group(10, 1, question("c")), group(null, 0, question("d"))));

        String html = mockMvc.perform(get("/admin/questions").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertEquals(2, html.split("結果を送信</button>", -1).length);
        assertTrue(html.contains("action=\"/admin/questions/requests/20/send\""));
        assertTrue(html.contains("data-count=\"2\""));
        assertTrue(html.contains("name=\"_csrf\""));
        assertFalse(html.contains("/admin/questions/requests/10/send"));
        assertEquals(2, html.split("残り1問を判定すると送信できます", -1).length);
        assertTrue(html.contains("&lt;b&gt;説明&lt;/b&gt;"));
        assertTrue(html.contains("<span class=\"tab-count\">4</span>"));
    }

    @Test
    void 大会運営で開くと3つの一覧とloginUserが入る() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        viewModel.setRole("ORGANIZER");
        viewModel.setRoleLabel("大会運営");
        when(userService.toViewModel(any())).thenReturn(viewModel);

        List<QuestionListItemViewModel> approved = List.of(question("approved"));
        List<QuestionListItemViewModel> drafts = List.of(question("draft"));
        List<RequestedQuestionGroupViewModel> requested = List.of(group(null, 0, question("requested")));
        when(questionService.getApprovedQuestions(any(), any(), any())).thenReturn(approved);
        when(questionService.getDraftQuestions(any())).thenReturn(drafts);
        when(questionService.getRequestedQuestionGroups(any())).thenReturn(requested);

        mockMvc.perform(get("/admin/questions").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-list"))
                .andExpect(model().attribute("loginUser", viewModel))
                .andExpect(model().attribute("approvedQuestions", approved))
                .andExpect(model().attribute("draftQuestions", drafts))
                .andExpect(model().attribute("requestedGroups", requested));

        verify(userService).toViewModel(argThat(u -> u != null && u.getId() == 2));
        verify(questionService).getDraftQuestions(argThat(u -> u != null && u.getId() == 2));
        verify(questionService).getRequestedQuestionGroups(argThat(u -> u != null && u.getId() == 2));
    }

    @Test
    void 管理者で開くと管理者のログイン情報がserviceに渡る() throws Exception {
        when(questionService.getApprovedQuestions(any(), any(), any())).thenReturn(List.of());
        when(questionService.getDraftQuestions(any())).thenReturn(List.of());
        when(questionService.getRequestedQuestionGroups(any())).thenReturn(List.of());

        mockMvc.perform(get("/admin/questions").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-list"));

        verify(questionService).getDraftQuestions(argThat(u -> u != null && u.getId() == 1 && u.getRole().equals("ADMIN")));
        verify(questionService).getRequestedQuestionGroups(argThat(u -> u != null && u.getId() == 1 && u.getRole().equals("ADMIN")));
    }

    @Test
    void 一覧の画面に問題と詳細へのリンクを文字として表示する() throws Exception {
        when(userService.toViewModel(any())).thenReturn(new UserViewModel());
        QuestionListItemViewModel approved = question("<script>alert(1)</script>");
        approved.setDifficultyName("中級");
        QuestionListItemViewModel requested = question("requested");
        requested.setStatusLabel("拒否");
        requested.setReviewReason("直してください");
        when(questionService.getApprovedQuestions(eq("問題"), eq(2), any())).thenReturn(List.of(approved));
        when(questionService.getRequestedQuestionGroups(any())).thenReturn(List.of(group(null, 0, requested)));
        Difficulty difficulty = new Difficulty();
        difficulty.setId(2);
        difficulty.setName("中級");
        when(difficultyService.getAllDifficulties()).thenReturn(List.of(difficulty));

        String html = mockMvc.perform(get("/admin/questions").param("keyword", "問題").param("difficulty", "2")
                        .flashAttr("errorMessage", "問題が見つかりません").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertTrue(html.contains("href=\"/admin/questions/7\""));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("difficulty-badge--intermediate"));
        assertTrue(html.contains("decision-badge--returned"));
        assertTrue(html.contains("直してください"));
        assertTrue(html.contains("問題がありません"));
        assertTrue(html.contains("問題が見つかりません"));
        assertTrue(html.contains("value=\"問題\""));
        assertTrue(html.contains("<option value=\"2\" selected=\"selected\">中級</option>"));
        assertTrue(html.contains("src=\"/js/admin/question-list.js\""));
    }

    @Test
    void 一覧と問題詳細は編集できる問題にだけ編集のリンクを出す() throws Exception {
        when(userService.toViewModel(any())).thenReturn(new UserViewModel());
        QuestionListItemViewModel editable = question("approved");
        editable.setEditable(true);
        QuestionListItemViewModel draft = question("draft");
        draft.setId(8);
        draft.setEditable(true);
        QuestionListItemViewModel locked = question("locked");
        locked.setId(9);
        when(questionService.getApprovedQuestions(any(), any(), any())).thenReturn(List.of(editable, locked));
        when(questionService.getDraftQuestions(any())).thenReturn(List.of(draft));

        String html = mockMvc.perform(get("/admin/questions").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("href=\"/admin/questions/7/edit\""));
        assertTrue(html.contains("href=\"/admin/questions/8/edit\""));
        assertFalse(html.contains("href=\"/admin/questions/9/edit\""));

        QuestionDetailViewModel detail = new QuestionDetailViewModel();
        detail.setId(3);
        assertFalse(detailHtml(detail).contains("/admin/questions/3/edit"));
        detail.setEditable(true);
        assertTrue(detailHtml(detail).contains("href=\"/admin/questions/3/edit\""));
    }

    @Test
    void 一覧と問題詳細は削除できる問題にだけ削除のボタンを出す() throws Exception {
        when(userService.toViewModel(any())).thenReturn(new UserViewModel());
        QuestionListItemViewModel approved = question("\"approved\"<b>");
        approved.setDeletable(true);
        QuestionListItemViewModel draft = question("draft");
        draft.setId(8);
        draft.setDeletable(true);
        QuestionListItemViewModel locked = question("locked");
        locked.setId(9);
        when(questionService.getApprovedQuestions(any(), any(), any())).thenReturn(List.of(approved, locked));
        when(questionService.getDraftQuestions(any())).thenReturn(List.of(draft));

        String html = mockMvc.perform(get("/admin/questions").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("src=\"/js/admin/question-delete.js\""));
        assertTrue(html.contains("class=\"delete-form\" method=\"post\" id=\"delete-7\""));
        assertTrue(html.contains("action=\"/admin/questions/7/delete\""));
        assertTrue(html.contains("name=\"_csrf\""));
        assertTrue(html.contains("data-name=\"&quot;approved&quot;&lt;b&gt;\""));
        assertTrue(html.contains("form=\"delete-7\""));
        assertTrue(html.contains("action=\"/admin/questions/8/delete\""));
        assertTrue(html.contains("form=\"delete-8\""));
        assertFalse(html.contains("/admin/questions/9/delete"));
        assertFalse(html.contains("form=\"delete-9\""));

        QuestionDetailViewModel detail = new QuestionDetailViewModel();
        detail.setId(3);
        detail.setName("詳細の問題");
        assertFalse(detailHtml(detail).contains("/admin/questions/3/delete"));
        assertFalse(detailHtml(detail).contains(">削除</button>"));
        detail.setDeletable(true);
        String deletable = detailHtml(detail);
        // 外部の Monaco より先に読み込まないと、確認が出ないまま削除を送れる時間ができる
        int deleteScript = deletable.indexOf("src=\"/js/admin/question-delete.js\"");
        assertTrue(deleteScript >= 0 && deleteScript < deletable.indexOf("monaco-editor"));
        assertTrue(deletable.contains("class=\"delete-form\" id=\"deleteForm\" method=\"post\""));
        assertTrue(deletable.contains("form=\"deleteForm\""));
        assertTrue(deletable.contains("action=\"/admin/questions/3/delete\""));
        assertTrue(deletable.contains("data-name=\"詳細の問題\""));
        assertTrue(deletable.contains(">削除</button>"));
    }

    @Test
    void 一覧に管理用の名称と作成者と使う大会を文字として表示する() throws Exception {
        when(userService.toViewModel(any())).thenReturn(new UserViewModel());
        QuestionTournamentViewModel tournament = new QuestionTournamentViewModel();
        tournament.setId(12);
        tournament.setName("夏<大会>");
        tournament.setStatusLabel("開催中");
        QuestionListItemViewModel used = question("used");
        used.setManagementName("<b>2027年夏</b>");
        used.setCreatedUserName("山田");
        used.setTournaments(List.of(tournament));
        QuestionListItemViewModel unused = question("unused");
        unused.setCreatedUserName("佐藤");
        QuestionListItemViewModel draft = question("draft");
        draft.setManagementName("no"); // Thymeleaf が偽として扱う文字列
        draft.setCreatedUserName("鈴木");
        QuestionListItemViewModel requested = question("requested");
        requested.setStatusLabel("判定待ち");
        requested.setManagementName("確認用");
        requested.setCreatedUserName("田中");
        when(questionService.getApprovedQuestions(any(), any(), any())).thenReturn(List.of(used, unused));
        when(questionService.getDraftQuestions(any())).thenReturn(List.of(draft));
        when(questionService.getRequestedQuestionGroups(any())).thenReturn(List.of(group(null, 0, requested)));

        String html = html(get("/admin/questions").with(user(loginUser(2, false, true))));

        assertTrue(html.contains("管理用: &lt;b&gt;2027年夏&lt;/b&gt;"));
        assertTrue(html.contains("作成者: 山田") && html.contains("作成者: 佐藤"));
        assertTrue(html.contains("管理用: no") && html.contains("作成者: 鈴木"));
        assertTrue(html.contains("管理用: 確認用") && html.contains("作成者: 田中"));
        // 未入力の問題には、名称の欄を出さない
        assertEquals(4, html.split("管理用: ", -1).length);
        assertTrue(html.contains("href=\"/admin/tournaments/12\""));
        assertTrue(html.contains("夏&lt;大会&gt;</a>"));
        assertTrue(html.contains("（開催中）"));
        // 使う大会がない1問だけに「なし」を出す
        assertEquals(2, html.split(">なし<", -1).length);
    }

    @Test
    void 一覧の難易度が空なら絞り込まない() throws Exception {
        mockMvc.perform(get("/admin/questions").param("keyword", "").param("difficulty", "")
                        .with(user(loginUser(1, true, false))))
                .andExpect(status().isOk());

        verify(questionService).getApprovedQuestions(eq(""), eq(null), any());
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

    @Test
    void newForm_organizer_showsForm() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        when(userService.toViewModel(any())).thenReturn(viewModel);
        List<Difficulty> difficulties = List.of(new Difficulty());
        List<Language> languages = List.of(new Language());
        when(difficultyService.getAllDifficulties()).thenReturn(difficulties);
        when(languageService.getAllLanguages()).thenReturn(languages);

        mockMvc.perform(get("/admin/questions/new").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-form"))
                .andExpect(model().attributeExists("questionForm"))
                .andExpect(model().attribute("difficulties", difficulties))
                .andExpect(model().attribute("languages", languages))
                .andExpect(model().attribute("loginUser", viewModel));
    }

    @Test
    void newForm_user_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/questions/new").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_valid_redirectsToListWithMessage() throws Exception {
        when(questionService.createQuestion(any(), any())).thenReturn(10);
        byte[] bytes = {1, 2, 3};

        mockMvc.perform(multipart("/admin/questions")
                        .file(new MockMultipartFile("images", "a.png", "image/png", bytes))
                        .param("name", "問題A")
                        .with(csrf())
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/admin/questions"))
                .andExpect(flash().attribute("successMessage", "問題を登録しました"));

        ArgumentCaptor<QuestionForm> captor = ArgumentCaptor.forClass(QuestionForm.class);
        verify(questionService).createQuestion(captor.capture(), argThat(u -> u != null && u.getId() == 2));
        assertEquals("問題A", captor.getValue().getName());
        assertEquals("a.png", captor.getValue().getImages().get(0).getOriginalFilename());
    }

    @Test
    void create_bindsIndexedRows() throws Exception {
        when(questionService.createQuestion(any(), any())).thenReturn(10);

        mockMvc.perform(multipart("/admin/questions")
                        .param("sections[0].name", "制約")
                        .param("testcases[0].expectedOutput", "6")
                        .param("testcases[0].sample", "true")
                        .param("modelAnswers[0].languageId", "1")
                        .with(csrf())
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<QuestionForm> captor = ArgumentCaptor.forClass(QuestionForm.class);
        verify(questionService).createQuestion(captor.capture(), any());
        QuestionForm form = captor.getValue();
        assertEquals("制約", form.getSections().get(0).getName());
        assertEquals("6", form.getTestcases().get(0).getExpectedOutput());
        assertTrue(form.getTestcases().get(0).isSample());
        assertEquals(1, form.getModelAnswers().get(0).getLanguageId());
    }

    @Test
    void create_invalid_redirectsToFormWithErrorAndInput() throws Exception {
        when(questionService.createQuestion(any(), any()))
                .thenThrow(new InvalidQuestionInputException("問題名を入力してください"));

        mockMvc.perform(multipart("/admin/questions")
                        .file(new MockMultipartFile("images", "a.png", "image/png", new byte[]{1, 2, 3}))
                        .param("statement", "入力した問題文")
                        .param("sections[0].name", "制約")
                        .with(csrf())
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/questions/new"))
                .andExpect(flash().attribute("errorMessage", "問題名を入力してください"))
                .andExpect(flash().attribute("questionForm", org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.hasProperty("statement", org.hamcrest.Matchers.is("入力した問題文")),
                        org.hamcrest.Matchers.hasProperty("sections", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.hasProperty("name", org.hamcrest.Matchers.is("制約")))),
                        org.hamcrest.Matchers.hasProperty("images", org.hamcrest.Matchers.empty()))));
    }

    @Test
    void newForm_withFlashedForm_keepsInput() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        when(userService.toViewModel(any())).thenReturn(viewModel);
        List<Difficulty> difficulties = List.of(new Difficulty());
        List<Language> languages = List.of(new Language());
        when(difficultyService.getAllDifficulties()).thenReturn(difficulties);
        when(languageService.getAllLanguages()).thenReturn(languages);
        QuestionForm form = new QuestionForm();
        form.setStatement("入力した問題文");

        mockMvc.perform(get("/admin/questions/new")
                        .flashAttr("questionForm", form)
                        .flashAttr("errorMessage", "x")
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-form"))
                .andExpect(model().attribute("questionForm", org.hamcrest.Matchers.sameInstance(form)))
                .andExpect(model().attribute("errorMessage", "x"))
                .andExpect(model().attribute("difficulties", difficulties))
                .andExpect(model().attribute("languages", languages))
                .andExpect(model().attribute("loginUser", viewModel));
    }

    @Test
    void create_withoutCsrf_isForbidden() throws Exception {
        mockMvc.perform(multipart("/admin/questions")
                        .param("name", "問題A")
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_user_isForbidden() throws Exception {
        mockMvc.perform(multipart("/admin/questions")
                        .param("name", "問題A")
                        .with(csrf())
                        .with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void image_returnsBytesWithContentType() throws Exception {
        byte[] bytes = {9, 8, 7};
        QuestionImageViewModel image = new QuestionImageViewModel();
        image.setMimetype("image/png");
        image.setContent(bytes);
        when(questionService.getQuestionImage("abc")).thenReturn(image);

        mockMvc.perform(get("/admin/questions/images/abc").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(result -> assertArrayEquals(bytes, result.getResponse().getContentAsByteArray()));
    }

    @Test
    void image_invalidUuid_returns404() throws Exception {
        when(questionService.getQuestionImage("abc")).thenThrow(new QuestionImageNotFoundException("画像が見つかりません"));

        mockMvc.perform(get("/admin/questions/images/abc").with(user(loginUser(2, false, true))))
                .andExpect(status().isNotFound());
    }

    @Test
    void image_user_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/questions/images/abc").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void 削除_管理者なら一覧へリダイレクトして成功の文言を出す() throws Exception {
        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("successMessage", "問題を削除しました"));

        verify(questionService).deleteQuestion(eq(5), any(LoginUserDetails.class));
    }

    @Test
    void 削除_大会運営でも一覧へリダイレクトしてserviceを呼ぶ() throws Exception {
        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("successMessage", "問題を削除しました"));

        verify(questionService).deleteQuestion(eq(5), any(LoginUserDetails.class));
    }

    @Test
    void 削除_利用者なら403() throws Exception {
        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());

        verify(questionService, never()).deleteQuestion(anyInt(), any());
    }

    @Test
    void 削除_CSRFトークンがなければ403() throws Exception {
        mockMvc.perform(post("/admin/questions/5/delete").with(user(loginUser(1, true, false))))
                .andExpect(status().isForbidden());

        verify(questionService, never()).deleteQuestion(anyInt(), any());
    }

    @Test
    void 削除_大会で出題する問題なら一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        doThrow(new QuestionInUpcomingTournamentException("開催前または開催中の大会で出題する問題は削除できません"))
                .when(questionService).deleteQuestion(eq(5), any());

        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "開催前または開催中の大会で出題する問題は削除できません"));
    }

    @Test
    void 削除_問題がなければ一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        doThrow(new QuestionNotFoundException("問題が見つかりません"))
                .when(questionService).deleteQuestion(eq(5), any());

        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "問題が見つかりません"));
    }

    @Test
    void 削除_権限がなければ一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        doThrow(new QuestionDeleteNotAllowedException("この問題を削除する権限がありません"))
                .when(questionService).deleteQuestion(eq(5), any());

        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "この問題を削除する権限がありません"));
    }

    @Test
    void 削除_承認待ちなら一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        doThrow(new QuestionAwaitingReviewException("承認待ちの問題は削除できません"))
                .when(questionService).deleteQuestion(eq(5), any());

        mockMvc.perform(post("/admin/questions/5/delete").with(csrf()).with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "承認待ちの問題は削除できません"));
    }

    @Test
    void リクエスト_大会運営なら一覧へリダイレクトしてserviceを呼ぶ() throws Exception {
        mockMvc.perform(post("/admin/questions/requests")
                        .param("questionIds", "3", "5").param("description", "確認お願いします")
                        .with(csrf()).with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("successMessage", "リクエストを送信しました"));

        ArgumentCaptor<QuestionRequestForm> form = ArgumentCaptor.forClass(QuestionRequestForm.class);
        verify(requestService).createRequest(form.capture(), argThat(u -> u != null && u.getId() == 2));
        assertEquals(List.of(3, 5), form.getValue().getQuestionIds());
        assertEquals("確認お願いします", form.getValue().getDescription());
    }

    @Test
    void リクエスト_何も選ばなければ空のformでserviceを呼ぶ() throws Exception {
        mockMvc.perform(post("/admin/questions/requests").with(csrf()).with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"));

        ArgumentCaptor<QuestionRequestForm> form = ArgumentCaptor.forClass(QuestionRequestForm.class);
        verify(requestService).createRequest(form.capture(), any());
        assertEquals(List.of(), form.getValue().getQuestionIds());
    }

    @Test
    void リクエスト_入力エラーなら一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        assertRequestError(new InvalidQuestionRequestInputException("問題を選択してください"));
    }

    @Test
    void リクエスト_権限がなければ一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        assertRequestError(new QuestionRequestNotAllowedException("この問題のリクエストを送る権限がありません"));
    }

    @Test
    void リクエスト_承認待ちなら一覧へリダイレクトしてエラーの文言を出す() throws Exception {
        assertRequestError(new QuestionAwaitingReviewException("「問題3」は承認待ちのため、リクエストできません"));
    }

    private void assertRequestError(RuntimeException e) throws Exception {
        doThrow(e).when(requestService).createRequest(any(), any());

        mockMvc.perform(post("/admin/questions/requests").param("questionIds", "3")
                        .with(csrf()).with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", e.getMessage()));
    }

    @Test
    void リクエスト_利用者なら403() throws Exception {
        mockMvc.perform(post("/admin/questions/requests").param("questionIds", "3")
                        .with(csrf()).with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());

        verify(requestService, never()).createRequest(any(), any());
    }

    @Test
    void リクエスト_CSRFトークンがなければ403() throws Exception {
        mockMvc.perform(post("/admin/questions/requests").param("questionIds", "3")
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().isForbidden());

        verify(requestService, never()).createRequest(any(), any());
    }

    @Test
    void 判断を保存すると問題詳細へ戻り成功の文言を出す() throws Exception {
        mockMvc.perform(post("/admin/questions/requests/1/questions/2/review")
                        .param("decision", "not_approved").param("reason", "直してください")
                        .with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions/2"))
                .andExpect(flash().attribute("successMessage", "判断を保存しました"));

        verify(requestService).reviewQuestion(eq(1), eq(2),
                argThat(form -> "not_approved".equals(form.getDecision()) && "直してください".equals(form.getReason())),
                argThat(u -> u != null && u.getId() == 1));
    }

    @Test
    void 判断の権限がなければ一覧へ戻りエラーを出す() throws Exception {
        assertReviewError(new QuestionReviewNotAllowedException("問題の判断は管理者だけが行えます"));
    }

    @Test
    void 判断の入力エラーなら一覧へ戻りエラーを出す() throws Exception {
        assertReviewError(new InvalidQuestionReviewInputException("拒否の理由を入力してください"));
    }

    @Test
    void リクエストの問題が見つからなければ一覧へ戻りエラーを出す() throws Exception {
        assertReviewError(new RequestQuestionNotFoundException("この問題はリクエストに含まれていません"));
    }

    private void assertReviewError(RuntimeException e) throws Exception {
        doThrow(e).when(requestService).reviewQuestion(anyInt(), anyInt(), any(), any());

        mockMvc.perform(post("/admin/questions/requests/1/questions/2/review").param("decision", "approved")
                        .with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", e.getMessage()));
    }

    @Test
    void 利用者は判断を送れない() throws Exception {
        mockMvc.perform(post("/admin/questions/requests/1/questions/2/review").param("decision", "approved")
                        .with(csrf()).with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());

        verify(requestService, never()).reviewQuestion(anyInt(), anyInt(), any(), any());
    }

    @Test
    void 結果を送信すると一覧へ戻り成功の文言を出す() throws Exception {
        mockMvc.perform(post("/admin/questions/requests/1/send")
                        .with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("successMessage", "結果を送信しました"));

        verify(requestService).sendReviewResult(eq(1), argThat(u -> u != null && u.getId() == 1));
    }

    @Test
    void 送信の権限がなければ一覧へ戻りエラーを出す() throws Exception {
        assertSendError(new QuestionReviewNotAllowedException("結果を送信済みです"));
    }

    @Test
    void 送信するリクエストがなければ一覧へ戻りエラーを出す() throws Exception {
        assertSendError(new RequestQuestionNotFoundException("リクエストが見つかりません"));
    }

    @Test
    void 未判断の問題があれば一覧へ戻りエラーを出す() throws Exception {
        assertSendError(new UnreviewedQuestionRemainingException("まだ判断していない問題があります"));
    }

    private void assertSendError(RuntimeException e) throws Exception {
        doThrow(e).when(requestService).sendReviewResult(anyInt(), any());

        mockMvc.perform(post("/admin/questions/requests/1/send")
                        .with(csrf()).with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", e.getMessage()));
    }

    @Test
    void 利用者は結果を送信できない() throws Exception {
        mockMvc.perform(post("/admin/questions/requests/1/send")
                        .with(csrf()).with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());

        verify(requestService, never()).sendReviewResult(anyInt(), any());
    }

    // ---- 登録・編集の画面の中身 ----

    private void givenChoices() {
        when(userService.toViewModel(any())).thenReturn(new UserViewModel());
        Difficulty easy = new Difficulty();
        easy.setId(1);
        easy.setName("初級");
        Difficulty normal = new Difficulty();
        normal.setId(2);
        normal.setName("中級");
        normal.setEstimatedDuration(30);
        normal.setPoints(300);
        when(difficultyService.getAllDifficulties()).thenReturn(List.of(easy, normal));
        Language java = new Language();
        java.setId(1);
        java.setName("Java");
        Language python = new Language();
        python.setId(2);
        python.setName("Python");
        when(languageService.getAllLanguages()).thenReturn(List.of(java, python));
    }

    private TestcaseForm testcase(String stdin, String expectedOutput, boolean sample) {
        TestcaseForm testcase = new TestcaseForm();
        testcase.setStdin(stdin);
        testcase.setExpectedOutput(expectedOutput);
        testcase.setSample(sample);
        return testcase;
    }

    private QuestionForm filledForm() {
        QuestionForm form = new QuestionForm();
        form.setName("合計\"値\"");
        form.setManagementName("夏<作成>");
        form.setDifficulty(2);
        form.setNotes("備考の値");
        form.setStatement("</textarea><script>alert(1)</script>");
        form.setExplanationInput("入力の値");
        form.setExplanationOutput("出力の値");
        SectionForm section = new SectionForm();
        section.setName("制約");
        section.setContent("1 <= N");
        form.getSections().add(section);
        form.getTestcases().add(testcase("\n5", "sample-out", true));
        form.getTestcases().add(testcase(null, "judge-out", false));
        ModelAnswerForm answer = new ModelAnswerForm();
        answer.setLanguageId(2);
        answer.setAnswer("print(1)");
        form.getModelAnswers().add(answer);
        return form;
    }

    private String html(org.springframework.test.web.servlet.RequestBuilder request) throws Exception {
        return mockMvc.perform(request).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void 登録の画面は空の欄と登録の送り先を出す() throws Exception {
        givenChoices();

        String html = html(get("/admin/questions/new").with(user(loginUser(2, false, true))));

        assertTrue(html.contains("action=\"/admin/questions\""));
        assertTrue(html.contains("enctype=\"multipart/form-data\""));
        assertTrue(html.contains("name=\"_csrf\" value="));
        assertTrue(html.contains(">新規作成</span>"));
        assertTrue(html.contains("目安 30分"));
        assertTrue(html.contains("300点"));
        assertFalse(html.contains("difficulty-option selected"));
        assertFalse(html.contains("偶数"));
        assertFalse(html.contains("class=\"example-item\""));
        assertFalse(html.contains("role=\"alert\""));
    }

    @Test
    void 編集の画面は今の値と編集の送り先を出す() throws Exception {
        givenChoices();
        when(questionService.getQuestionForm(eq(5), any())).thenReturn(filledForm());

        String html = html(get("/admin/questions/5/edit").with(user(loginUser(2, false, true))));

        assertTrue(html.contains("action=\"/admin/questions/5/edit\""));
        assertTrue(html.contains(">編集</span>"));
        assertTrue(html.contains("value=\"合計&quot;値&quot;\""));
        assertTrue(html.contains("name=\"managementName\""));
        assertTrue(html.contains("value=\"夏&lt;作成&gt;\""));
        assertTrue(html.contains("name=\"difficulty\" value=\"2\""));
        assertTrue(html.contains("class=\"difficulty-option selected\" data-id=\"2\""));
        assertTrue(html.contains("&lt;/textarea&gt;&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("備考の値") && html.contains("入力の値") && html.contains("出力の値"));
        assertTrue(html.contains("name=\"sections[0].name\" value=\"制約\""));
        assertTrue(html.contains("name=\"sections[0].content\" value=\"1 &lt;= N\""));
        // textarea の直後の改行はブラウザが1つ捨てるので、値の前に1つ多く出す
        assertTrue(html.contains("\n\n5</textarea>"));
        // サンプルは入力例・出力例、それ以外はテストケースの欄に出す
        String examples = html.substring(html.indexOf("id=\"exampleList\""), html.indexOf("id=\"addExample\""));
        String tests = html.substring(html.indexOf("id=\"testList\""), html.indexOf("id=\"addTest\""));
        assertTrue(examples.contains("sample-out") && !examples.contains("judge-out"));
        assertTrue(tests.contains("judge-out") && !tests.contains("sample-out"));
        assertTrue(html.replaceAll("\\s+", " ").contains("<option value=\"2\" selected=\"selected\">Python</option>"));
        assertTrue(html.contains("print(1)</textarea>"));
    }

    @Test
    void 入力エラーのあとの登録の画面は文言と入力値と画像の案内を出す() throws Exception {
        givenChoices();

        String html = html(get("/admin/questions/new").flashAttr("questionForm", filledForm())
                .flashAttr("errorMessage", "難易度を選択してください").with(user(loginUser(2, false, true))));

        assertTrue(html.contains("action=\"/admin/questions\""));
        assertTrue(html.contains("role=\"alert\">難易度を選択してください</p>"));
        assertTrue(html.contains("もう一度選んでください"));
        assertTrue(html.contains("sample-out"));
    }

    // ---- 編集 ----

    @Test
    void 編集の画面には今の値のフォームと選択肢と問題のidが入る() throws Exception {
        UserViewModel viewModel = new UserViewModel();
        viewModel.setName("太郎");
        when(userService.toViewModel(any())).thenReturn(viewModel);
        List<Difficulty> difficulties = List.of(new Difficulty());
        List<Language> languages = List.of(new Language());
        when(difficultyService.getAllDifficulties()).thenReturn(difficulties);
        when(languageService.getAllLanguages()).thenReturn(languages);
        QuestionForm form = new QuestionForm();
        when(questionService.getQuestionForm(eq(5), argThat(u -> u != null && u.getId() == 2))).thenReturn(form);

        mockMvc.perform(get("/admin/questions/5/edit").with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-form"))
                .andExpect(model().attribute("questionForm", org.hamcrest.Matchers.sameInstance(form)))
                .andExpect(model().attribute("questionId", 5))
                .andExpect(model().attribute("difficulties", difficulties))
                .andExpect(model().attribute("languages", languages))
                .andExpect(model().attribute("loginUser", viewModel));
    }

    @Test
    void 入力エラーのあとの編集の画面は入力値を残し権限も確かめる() throws Exception {
        QuestionForm flashed = new QuestionForm();
        flashed.setStatement("入力した問題文");
        when(questionService.getQuestionForm(eq(5), any())).thenReturn(new QuestionForm());

        mockMvc.perform(get("/admin/questions/5/edit")
                        .flashAttr("questionForm", flashed)
                        .flashAttr("errorMessage", "x")
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().isOk())
                .andExpect(model().attribute("questionForm", org.hamcrest.Matchers.sameInstance(flashed)))
                .andExpect(model().attribute("errorMessage", "x"));
        verify(questionService).getQuestionForm(eq(5), any());
    }

    @Test
    void 編集の権限がなければ一覧へ戻す() throws Exception {
        when(questionService.getQuestionForm(eq(5), any()))
                .thenThrow(new QuestionEditNotAllowedException("この問題を編集する権限がありません"));

        mockMvc.perform(get("/admin/questions/5/edit").with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "この問題を編集する権限がありません"));
    }

    @Test
    void 編集する問題がなければ一覧へ戻す() throws Exception {
        when(questionService.getQuestionForm(eq(5), any())).thenThrow(new QuestionNotFoundException("問題が見つかりません"));

        mockMvc.perform(get("/admin/questions/5/edit").with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "問題が見つかりません"));
    }

    @Test
    void 利用者は編集の画面を開けない() throws Exception {
        mockMvc.perform(get("/admin/questions/5/edit").with(user(loginUser(3, false, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void 更新すると一覧へ戻り文言を出す() throws Exception {
        mockMvc.perform(multipart("/admin/questions/5/edit")
                        .file(new MockMultipartFile("images", "a.png", "image/png", new byte[]{1, 2, 3}))
                        .param("name", "問題A")
                        .param("testcases[0].expectedOutput", "6")
                        .with(csrf())
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("successMessage", "問題を更新しました"));

        ArgumentCaptor<QuestionForm> captor = ArgumentCaptor.forClass(QuestionForm.class);
        verify(questionService).updateQuestion(eq(5), captor.capture(), argThat(u -> u != null && u.getId() == 2));
        assertEquals("問題A", captor.getValue().getName());
        assertEquals("6", captor.getValue().getTestcases().get(0).getExpectedOutput());
        assertEquals("a.png", captor.getValue().getImages().get(0).getOriginalFilename());
    }

    @Test
    void 更新の入力エラーは編集の画面へ戻し入力値を渡す() throws Exception {
        doThrow(new InvalidQuestionEditInputException(5, "問題名を入力してください"))
                .when(questionService).updateQuestion(eq(5), any(), any());

        mockMvc.perform(multipart("/admin/questions/5/edit")
                        .file(new MockMultipartFile("images", "a.png", "image/png", new byte[]{1, 2, 3}))
                        .param("statement", "入力した問題文")
                        .with(csrf())
                        .with(user(loginUser(2, false, true))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/questions/5/edit"))
                .andExpect(flash().attribute("errorMessage", "問題名を入力してください"))
                .andExpect(flash().attribute("questionForm", org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.hasProperty("statement", org.hamcrest.Matchers.is("入力した問題文")),
                        org.hamcrest.Matchers.hasProperty("images", org.hamcrest.Matchers.empty()))));
    }

    @Test
    void 更新の権限がなければ一覧へ戻す() throws Exception {
        doThrow(new QuestionEditNotAllowedException("開催中または終了した大会で出題した問題は編集できません"))
                .when(questionService).updateQuestion(eq(5), any(), any());

        mockMvc.perform(multipart("/admin/questions/5/edit")
                        .with(csrf())
                        .with(user(loginUser(1, true, false))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "開催中または終了した大会で出題した問題は編集できません"));
    }

    @Test
    void CSRFトークンがなければ更新できない() throws Exception {
        mockMvc.perform(multipart("/admin/questions/5/edit").with(user(loginUser(2, false, true))))
                .andExpect(status().isForbidden());
        verify(questionService, never()).updateQuestion(anyInt(), any(), any());
    }

    @Test
    void 問題詳細の画面に問題とログインユーザーを渡す() throws Exception {
        LoginUserDetails loginUser = loginUser(2, false, true);
        UserViewModel userViewModel = new UserViewModel();
        QuestionDetailViewModel detail = new QuestionDetailViewModel();
        when(userService.toViewModel(any(LoginUserDetails.class))).thenReturn(userViewModel);
        when(questionService.getQuestionDetail(eq(3), any())).thenReturn(detail);

        mockMvc.perform(get("/admin/questions/3").with(user(loginUser)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/question-detail"))
                .andExpect(model().attribute("loginUser", userViewModel))
                .andExpect(model().attribute("question", detail));

        verify(questionService).getQuestionDetail(eq(3), argThat(u -> u.getId() == 2));
    }

    private String detailHtml(QuestionDetailViewModel detail) throws Exception {
        when(userService.toViewModel(any(LoginUserDetails.class))).thenReturn(new UserViewModel());
        when(questionService.getQuestionDetail(eq(3), any())).thenReturn(detail);
        return mockMvc.perform(get("/admin/questions/3").with(user(loginUser(1, true, false))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void 問題詳細の画面に問題の内容を文字として表示する() throws Exception {
        QuestionDetailViewModel detail = new QuestionDetailViewModel();
        detail.setDifficultyName("中級");
        detail.setEstimatedDuration(30);
        detail.setStatement("<script>alert(1)</script>");
        QuestionImageViewModel image = new QuestionImageViewModel();
        image.setName("uuid-1");
        image.setTitle("figure.png");
        detail.setImages(List.of(image));
        TestcaseViewModel testcase = new TestcaseViewModel();
        testcase.setStdin("12 34");
        testcase.setExpectedOutput("46");
        testcase.setSample(true);
        detail.setTestcases(List.of(testcase));
        ModelAnswerViewModel answer = new ModelAnswerViewModel();
        answer.setLanguageName("C++");
        answer.setAnswer("cout << \"<script>\";");
        detail.setModelAnswers(List.of(answer));

        String html = detailHtml(detail);

        assertTrue(html.contains("difficulty-badge--intermediate"));
        assertTrue(html.contains("目安 30分"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("/admin/questions/images/uuid-1"));
        assertTrue(html.contains("（サンプル）"));
        assertTrue(html.contains(">12 34</textarea>"));
        assertTrue(html.contains("data-code=\"cout &lt;&lt; &quot;&lt;script&gt;&quot;;\""));
    }

    @Test
    void 判定できる問題だけに保存済みの判断を入れた判定のフォームを出す() throws Exception {
        QuestionDetailViewModel detail = new QuestionDetailViewModel();
        detail.setId(3);
        assertFalse(detailHtml(detail).contains("judgeActionButton"));

        detail.setReviewRequestId(7);
        detail.setReviewDecisionLabel("拒否");
        detail.setReviewReason("直してください");
        String html = detailHtml(detail);

        assertTrue(html.contains("action=\"/admin/questions/requests/7/questions/3/review\""));
        assertTrue(html.contains("今の判断: 拒否"));
        assertTrue(html.contains(">直してください</textarea>"));
    }

    @Test
    void 見る権限がない問題の詳細は一覧へ戻す() throws Exception {
        when(questionService.getQuestionDetail(eq(3), any()))
                .thenThrow(new QuestionViewNotAllowedException("この問題を見る権限がありません"));

        mockMvc.perform(get("/admin/questions/3").with(user(loginUser(2, false, true))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "この問題を見る権限がありません"));
    }

    @Test
    void 見つからない問題の詳細は一覧へ戻す() throws Exception {
        when(questionService.getQuestionDetail(eq(99), any()))
                .thenThrow(new QuestionNotFoundException("問題が見つかりません"));

        mockMvc.perform(get("/admin/questions/99").with(user(loginUser(1, true, false))))
                .andExpect(redirectedUrl("/admin/questions"))
                .andExpect(flash().attribute("errorMessage", "問題が見つかりません"));
    }
}
