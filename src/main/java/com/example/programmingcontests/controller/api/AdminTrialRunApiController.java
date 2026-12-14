package com.example.programmingcontests.controller.api;

import com.example.programmingcontests.form.TrialRunForm;
import com.example.programmingcontests.service.TrialRunService;
import com.example.programmingcontests.viewmodel.TrialRunResultsViewModel;
import com.example.programmingcontests.viewmodel.TrialRunTokensViewModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 問題の登録・編集の画面の試し実行。POST で受け付けて Judge0 のトークンを返し、
 * 画面の JS が GET で結果を数秒おきに取りに来る。
 */
@RestController
@RequestMapping("/api/admin/trial-runs")
public class AdminTrialRunApiController {
    private final TrialRunService trialRunService;

    public AdminTrialRunApiController(TrialRunService trialRunService) {
        this.trialRunService = trialRunService;
    }

    @PostMapping
    public TrialRunTokensViewModel submit(@RequestBody TrialRunForm form) {
        return trialRunService.submit(form);
    }

    // tokens は「,」区切り
    @GetMapping
    public TrialRunResultsViewModel results(@RequestParam(defaultValue = "") List<String> tokens) {
        return trialRunService.getResults(tokens);
    }
}
