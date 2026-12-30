package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.service.RankingService;
import com.example.programmingcontests.viewmodel.ScoreboardViewModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** スコアボードの最新の値を JSON で返す API。開いたままの画面が、自動更新のために呼ぶ。 */
@RestController
@RequestMapping("/api/admin/tournaments/{id}/scoreboard")
public class AdminScoreboardApiController {
    private final RankingService rankingService;

    public AdminScoreboardApiController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    @GetMapping
    public ScoreboardViewModel getScoreboard(@PathVariable int id) {
        return rankingService.getScoreboard(id);
    }
}
