package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.QuestionForm;
import com.example.programmingcontests.form.QuestionRequestForm;
import com.example.programmingcontests.form.QuestionReviewForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.DifficultyService;
import com.example.programmingcontests.service.LanguageService;
import com.example.programmingcontests.service.QuestionService;
import com.example.programmingcontests.service.RequestService;
import com.example.programmingcontests.service.UserService;
import com.example.programmingcontests.viewmodel.QuestionImageViewModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/admin/questions")
public class AdminQuestionController {
    private final QuestionService questionService;
    private final LanguageService languageService;
    private final DifficultyService difficultyService;
    private final UserService userService;
    private final RequestService requestService;

    public AdminQuestionController(QuestionService questionService, LanguageService languageService,
                                   DifficultyService difficultyService, UserService userService,
                                   RequestService requestService) {
        this.questionService = questionService;
        this.languageService = languageService;
        this.difficultyService = difficultyService;
        this.userService = userService;
        this.requestService = requestService;
    }

    // 3つのタブの一覧をまとめて渡し、タブの切り替えは画面で行う。検索の条件は、承認済みのタブだけに使う
    @GetMapping
    public String list(@AuthenticationPrincipal LoginUserDetails loginUser,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Integer difficulty,
                       Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("approvedQuestions", questionService.getApprovedQuestions(keyword, difficulty, loginUser));
        model.addAttribute("draftQuestions", questionService.getDraftQuestions(loginUser));
        model.addAttribute("requestedGroups", questionService.getRequestedQuestionGroups(loginUser));
        model.addAttribute("difficulties", difficultyService.getAllDifficulties());
        model.addAttribute("keyword", keyword);
        model.addAttribute("difficulty", difficulty);
        return "admin/question-list";
    }

    @GetMapping("/new")
    public String newForm(@AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        // 入力エラーのあとは、フラッシュ属性の form がすでに model に入っている
        if (!model.containsAttribute("questionForm")) {
            model.addAttribute("questionForm", new QuestionForm());
        }
        addFormAttributes(loginUser, model);
        return "admin/question-form";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @ModelAttribute QuestionForm questionForm,
                         RedirectAttributes redirectAttributes) {
        questionService.createQuestion(questionForm, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "問題を登録しました");
        return "redirect:/admin/questions";
    }

    // 問題詳細。問題の内容、今の状態、チェックリクエストの履歴を渡す
    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @PathVariable int id,
                         Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("question", questionService.getQuestionDetail(id, loginUser));
        return "admin/question-detail";
    }

    // 登録と同じ画面を、今の値を入れて返す
    @GetMapping("/{id}/edit")
    public String editForm(@AuthenticationPrincipal LoginUserDetails loginUser,
                           @PathVariable int id,
                           Model model) {
        // 権限は、入力エラーのあと（フラッシュ属性の form がすでに model に入っているとき）も確かめる
        QuestionForm questionForm = questionService.getQuestionForm(id, loginUser);
        if (!model.containsAttribute("questionForm")) {
            model.addAttribute("questionForm", questionForm);
        }
        model.addAttribute("questionId", id);
        addFormAttributes(loginUser, model);
        return "admin/question-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @PathVariable int id,
                         @ModelAttribute QuestionForm questionForm,
                         RedirectAttributes redirectAttributes) {
        questionService.updateQuestion(id, questionForm, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "問題を更新しました");
        return "redirect:/admin/questions";
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal LoginUserDetails loginUser,
                         @PathVariable int id,
                         RedirectAttributes redirectAttributes) {
        questionService.deleteQuestion(id, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "問題を削除しました");
        return "redirect:/admin/questions";
    }

    // 一覧で選んだ問題を、まとめて1件のチェックリクエストとして送る
    @PostMapping("/requests")
    public String createRequest(@AuthenticationPrincipal LoginUserDetails loginUser,
                                @ModelAttribute QuestionRequestForm questionRequestForm,
                                RedirectAttributes redirectAttributes) {
        requestService.createRequest(questionRequestForm, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "リクエストを送信しました");
        return "redirect:/admin/questions";
    }

    // リクエストに含まれる問題1問の判断（許可、または理由つきの拒否）を保存する
    @PostMapping("/requests/{requestId}/questions/{questionId}/review")
    public String reviewQuestion(@AuthenticationPrincipal LoginUserDetails loginUser,
                                 @PathVariable int requestId,
                                 @PathVariable int questionId,
                                 @ModelAttribute QuestionReviewForm questionReviewForm,
                                 RedirectAttributes redirectAttributes) {
        requestService.reviewQuestion(requestId, questionId, questionReviewForm, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "判断を保存しました");
        return "redirect:/admin/questions/" + questionId;
    }

    // チェックリクエストの判断の結果を送信する（許可した問題を承認済みにし、作成者にメールで知らせる）
    @PostMapping("/requests/{requestId}/send")
    public String sendReviewResult(@AuthenticationPrincipal LoginUserDetails loginUser,
                                   @PathVariable int requestId,
                                   RedirectAttributes redirectAttributes) {
        requestService.sendReviewResult(requestId, loginUser);
        redirectAttributes.addFlashAttribute("successMessage", "結果を送信しました");
        return "redirect:/admin/questions";
    }

    // <img> から読み込まれる。保存した画像を、スクリプトとして解釈されないようにして返す
    @GetMapping("/images/{name}")
    public ResponseEntity<byte[]> image(@PathVariable String name) {
        QuestionImageViewModel image = questionService.getQuestionImage(name);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getMimetype()))
                .header("X-Content-Type-Options", "nosniff")
                .body(image.getContent());
    }

    private void addFormAttributes(LoginUserDetails loginUser, Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("difficulties", difficultyService.getAllDifficulties());
        model.addAttribute("languages", languageService.getAllLanguages());
    }
}
