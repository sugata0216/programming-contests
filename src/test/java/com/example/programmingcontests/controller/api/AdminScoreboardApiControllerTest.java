package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.exception.ScoreboardNotAvailableException;
import com.example.programmingcontests.exception.handler.ScoreboardNotAvailableApiExceptionHandler;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.security.SecurityConfig;
import com.example.programmingcontests.service.LoginUserDetailsService;
import com.example.programmingcontests.service.RankingService;
import com.example.programmingcontests.viewmodel.RankingViewModel;
import com.example.programmingcontests.viewmodel.ScoreboardViewModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminScoreboardApiController.class)
@Import({SecurityConfig.class, LoginUserDetailsService.class, ScoreboardNotAvailableApiExceptionHandler.class})
class AdminScoreboardApiControllerTest {
    private static final String URL = "/api/admin/tournaments/7/scoreboard";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RankingService rankingService;

    @MockitoBean
    private UserRepository userRepository;

    private LoginUserDetails loginUser(boolean isAdmin, boolean isOrganizer) {
        User user = new User();
        user.setId(1);
        user.setMail("user1@example.com");
        user.setName("太郎");
        user.setPassword("hash");
        user.setAdmin(isAdmin);
        user.setOrganizer(isOrganizer);
        return new LoginUserDetails(user);
    }

    @Test
    void 大会運営と管理者にスコアボードの値を返す() throws Exception {
        RankingViewModel ranking = new RankingViewModel();
        ranking.setRank(1);
        ranking.setUserName("花子<b>");
        ranking.setScoreText("1,400");
        ranking.setCrown(true);
        ScoreboardViewModel scoreboard = new ScoreboardViewModel();
        scoreboard.setRemainingSeconds(600);
        scoreboard.setAutoUpdating(true);
        scoreboard.setStatusLabel("自動更新中");
        scoreboard.setStatusText("提出があるたびに順位が更新されます。");
        scoreboard.setRankings(List.of(ranking));
        when(rankingService.getScoreboard(7)).thenReturn(scoreboard);

        mockMvc.perform(get(URL).with(user(loginUser(false, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingSeconds").value(600))
                .andExpect(jsonPath("$.autoUpdating").value(true))
                .andExpect(jsonPath("$.resultPublished").value(false))
                .andExpect(jsonPath("$.statusLabel").value("自動更新中"))
                .andExpect(jsonPath("$.statusText").value("提出があるたびに順位が更新されます。"))
                .andExpect(jsonPath("$.rankings[0].rank").value(1))
                .andExpect(jsonPath("$.rankings[0].userName").value("花子<b>"))
                .andExpect(jsonPath("$.rankings[0].scoreText").value("1,400"))
                .andExpect(jsonPath("$.rankings[0].crown").value(true));
        mockMvc.perform(get(URL).with(user(loginUser(true, false)))).andExpect(status().isOk());
    }

    @Test
    void 開けなければ404と文言を返す() throws Exception {
        when(rankingService.getScoreboard(7)).thenThrow(new ScoreboardNotAvailableException("大会が見つかりません"));

        mockMvc.perform(get(URL).with(user(loginUser(false, true))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("大会が見つかりません"));
    }

    @Test
    void 未ログインと利用者は使えない() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(URL).with(user(loginUser(false, false)))).andExpect(status().isForbidden());

        verifyNoInteractions(rankingService);
    }
}
