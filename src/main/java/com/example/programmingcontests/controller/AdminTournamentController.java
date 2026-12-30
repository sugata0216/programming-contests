package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.TournamentForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.EntryUserService;
import com.example.programmingcontests.service.RankingService;
import com.example.programmingcontests.service.TournamentService;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/tournaments")
public class AdminTournamentController {
    private final TournamentService tournamentService;
    private final EntryUserService entryUserService;
    private final RankingService rankingService;
    private final UserService userService;

    public AdminTournamentController(TournamentService tournamentService, EntryUserService entryUserService,
                                     RankingService rankingService, UserService userService) {
        this.tournamentService = tournamentService;
        this.entryUserService = entryUserService;
        this.rankingService = rankingService;
        this.userService = userService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String status,
                       @AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("tournaments", tournamentService.getTournaments(status));
        model.addAttribute("status", status);
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "admin/tournament-list";
    }

    @GetMapping("/new")
    public String newForm(@AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        // 入力エラーのあとは、フラッシュ属性の form がすでに model に入っている
        if (!model.containsAttribute("tournamentForm")) {
            model.addAttribute("tournamentForm", new TournamentForm());
        }
        model.addAttribute("questionOptions", tournamentService.getQuestionOptions());
        model.addAttribute("entryUrlPrefix", tournamentService.getEntryUrlPrefix());
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "admin/tournament-form";
    }

    @PostMapping
    public String create(@ModelAttribute TournamentForm tournamentForm,
                         RedirectAttributes redirectAttributes) {
        tournamentService.createTournament(tournamentForm);
        redirectAttributes.addFlashAttribute("successMessage", "大会を下書きとして保存しました");
        return "redirect:/admin/tournaments";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable int id, @AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("tournament", tournamentService.getAdminDetail(id));
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "admin/tournament-detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable int id, @AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        // 入力エラーのあとでも、大会が編集できるか（下書きか）は確かめる
        TournamentForm currentForm = tournamentService.getEditForm(id);
        // 入力エラーのあとは、フラッシュ属性の form がすでに model に入っている
        if (!model.containsAttribute("tournamentForm")) {
            model.addAttribute("tournamentForm", currentForm);
        }
        model.addAttribute("tournamentId", id);
        model.addAttribute("questionOptions", tournamentService.getQuestionOptions());
        model.addAttribute("entryUrlPrefix", tournamentService.getEntryUrlPrefix());
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "admin/tournament-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable int id, @ModelAttribute TournamentForm tournamentForm,
                         RedirectAttributes redirectAttributes) {
        tournamentService.updateTournament(id, tournamentForm);
        redirectAttributes.addFlashAttribute("successMessage", "大会を更新しました");
        return "redirect:/admin/tournaments";
    }

    @PostMapping("/{id}/publish")
    public String publish(@PathVariable int id, RedirectAttributes redirectAttributes) {
        tournamentService.publishTournament(id);
        redirectAttributes.addFlashAttribute("successMessage", "大会を公開しました");
        return "redirect:/admin/tournaments";
    }

    @PostMapping("/{id}/start")
    public String start(@PathVariable int id, RedirectAttributes redirectAttributes) {
        tournamentService.startTournament(id);
        redirectAttributes.addFlashAttribute("successMessage", "大会を開始しました");
        return "redirect:/admin/tournaments";
    }

    // 大会履歴詳細の「結果を公開する」から送られる。大会運営だけが使える(SecurityConfig)
    @PostMapping("/{id}/results/publish")
    public String publishResult(@PathVariable int id, RedirectAttributes redirectAttributes) {
        redirectAttributes.addAttribute("url", rankingService.publishResult(id));
        redirectAttributes.addFlashAttribute("successMessage", "結果を公開しました");
        return "redirect:/admin/history/{url}";
    }

    @GetMapping("/{id}/scoreboard")
    public String scoreboard(@PathVariable int id, Model model) {
        model.addAttribute("scoreboard", rankingService.getScoreboard(id));
        return "admin/scoreboard";
    }

    @GetMapping("/{id}/participants")
    public String participants(@PathVariable int id, @RequestParam(defaultValue = "1") int page,
                               @AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("participantPage", entryUserService.getParticipantPage(id, page));
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        return "admin/participant-list";
    }
}
