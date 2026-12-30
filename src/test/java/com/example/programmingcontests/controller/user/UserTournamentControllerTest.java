package com.example.programmingcontests.controller.user;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.TournamentEntryService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.TournamentDetailViewModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserTournamentController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class UserTournamentControllerTest {
    private static final String WAITING = "大会は終了しました。結果の公開をお待ちください。";
    private static final String RESULT_LINK = "href=\"/history/spring\"";
    private static final String ENTRY_CLOSED = "エントリー受付は終了しました。";
    private static final String WITHDRAWAL_CLOSED = "開始30分前を過ぎたため、辞退できません。";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TournamentEntryService tournamentEntryService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    private static TournamentDetailViewModel detail(boolean entered) {
        TournamentDetailViewModel detail = new TournamentDetailViewModel();
        detail.setName("春の大会");
        detail.setUrl("spring");
        detail.setEntered(entered);
        detail.setConfirmed(entered);
        return detail;
    }

    private ResultActions open(TournamentDetailViewModel detail) throws Exception {
        User user = new User();
        user.setId(3);
        user.setMail("user@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        when(tournamentEntryService.getTournamentDetail("spring", 3)).thenReturn(detail);
        return mockMvc.perform(get("/programmingContests/spring").with(user(new LoginUserDetails(user))))
                .andExpect(status().isOk());
    }

    @Test
    void 開催前は結果の案内を出さない() throws Exception {
        TournamentDetailViewModel detail = detail(false);
        detail.setEntryOpen(true);

        open(detail)
                .andExpect(content().string(containsString("action=\"/programmingContests/spring/entry\"")))
                .andExpect(content().string(not(containsString(WAITING))))
                .andExpect(content().string(not(containsString(RESULT_LINK))));
    }

    @Test
    void 開催中は受付と辞退の終了を今までどおり出す() throws Exception {
        TournamentDetailViewModel entered = detail(true);
        entered.setOngoing(true);
        open(entered)
                .andExpect(content().string(containsString("問題を見る")))
                .andExpect(content().string(containsString(WITHDRAWAL_CLOSED)))
                .andExpect(content().string(not(containsString(WAITING))));

        TournamentDetailViewModel notEntered = detail(false);
        notEntered.setOngoing(true);
        open(notEntered)
                .andExpect(content().string(containsString(ENTRY_CLOSED)))
                .andExpect(content().string(not(containsString(WAITING))));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void 終了して未公開なら公開を待つ文言だけを出す(boolean entered) throws Exception {
        TournamentDetailViewModel detail = detail(entered);
        detail.setFinished(true);

        open(detail)
                .andExpect(content().string(entered ? containsString("参加確定") : not(containsString("参加確定"))))
                .andExpect(content().string(containsString(WAITING)))
                .andExpect(content().string(not(containsString(RESULT_LINK))))
                .andExpect(content().string(not(containsString(ENTRY_CLOSED))))
                .andExpect(content().string(not(containsString(WITHDRAWAL_CLOSED))));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void 公開済みなら最終結果へのリンクを出す(boolean entered) throws Exception {
        TournamentDetailViewModel detail = detail(entered);
        detail.setFinished(true);
        detail.setResultPublished(true);

        open(detail)
                .andExpect(content().string(containsString(RESULT_LINK)))
                .andExpect(content().string(containsString("最終結果を見る")))
                .andExpect(content().string(not(containsString(WAITING))))
                .andExpect(content().string(not(containsString(ENTRY_CLOSED))))
                .andExpect(content().string(not(containsString(WITHDRAWAL_CLOSED))));
    }
}
