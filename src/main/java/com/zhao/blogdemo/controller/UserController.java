package com.zhao.blogdemo.controller;

import com.zhao.blogdemo.entity.User;
import com.zhao.blogdemo.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@RequestMapping("/user")
@Controller
public class UserController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        
        userService.getUserByUsername(userDetails.getUsername()).ifPresent(user -> {
            model.addAttribute("user", user);
        });
        
        return "user/profile";
    }

    @PostMapping("/profile/save")
    public String saveProfile(@AuthenticationPrincipal UserDetails userDetails,
                              @RequestParam String nickname,
                              @RequestParam String email,
                              @RequestParam(required = false) String newPassword,
                              @RequestParam(required = false) String confirmPassword,
                              RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        try {
            var userOpt = userService.getUserByUsername(userDetails.getUsername());
            if (userOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "用户不存在");
                return "redirect:/user/profile";
            }

            User user = userOpt.get();
            user.setNickname(nickname);
            user.setEmail(email);

            if (newPassword != null && !newPassword.isEmpty()) {
                if (!newPassword.equals(confirmPassword)) {
                    redirectAttributes.addFlashAttribute("error", "两次输入的密码不一致");
                    return "redirect:/user/profile";
                }
                user.setPassword(passwordEncoder.encode(newPassword));
            }

            userService.saveUser(user);
            redirectAttributes.addFlashAttribute("success", "个人信息修改成功！");
            return "redirect:/user/profile";
            
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "保存失败：" + e.getMessage());
            return "redirect:/user/profile";
        }
    }
}
