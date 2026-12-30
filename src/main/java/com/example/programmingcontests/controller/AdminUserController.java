package com.example.programmingcontests.controller;

import com.example.programmingcontests.form.UserRoleForm;
import com.example.programmingcontests.security.LoginUserDetails;
import com.example.programmingcontests.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "") String roleFilter,
                       @RequestParam(defaultValue = "1") int page,
                       @AuthenticationPrincipal LoginUserDetails loginUser, Model model) {
        model.addAttribute("loginUser", userService.toViewModel(loginUser));
        model.addAttribute("userPage", userService.getUserPage(keyword, roleFilter, page, loginUser.getId()));
        return "admin/user-management";
    }

    // keyword・roleFilter・page は、変更したあとに同じ条件の一覧へ戻すために受け取る
    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable int id, UserRoleForm form,
                             @RequestParam(defaultValue = "") String keyword,
                             @RequestParam(defaultValue = "") String roleFilter,
                             @RequestParam(defaultValue = "1") int page,
                             @AuthenticationPrincipal LoginUserDetails loginUser,
                             RedirectAttributes redirectAttributes) {
        userService.changeRole(id, form, loginUser.getId());
        redirectAttributes.addFlashAttribute("successMessage", "ロールを変更しました");
        if (!keyword.isEmpty()) {
            redirectAttributes.addAttribute("keyword", keyword);
        }
        if (!roleFilter.isEmpty()) {
            redirectAttributes.addAttribute("roleFilter", roleFilter);
        }
        if (page > 1) {
            redirectAttributes.addAttribute("page", page);
        }
        return "redirect:/admin/users";
    }
}
