package com.zhao.blogdemo.controller;

import com.zhao.blogdemo.entity.User;
import com.zhao.blogdemo.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    private final UserService userService;

    public LoginController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    @PostMapping("/register")
    public String doRegister(@RequestParam String username,
                            @RequestParam String nickname,
                            @RequestParam String email,
                            @RequestParam String password,
                            @RequestParam String confirmPassword,
                            Model model) {
        // 验证密码一致性
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的密码不一致");
            return "register";
        }

        // 验证用户名是否已存在
        if (userService.existsByUsername(username)) {
            model.addAttribute("error", "用户名已被注册");
            return "register";
        }

        // 验证邮箱是否已存在
        if (userService.existsByEmail(email)) {
            model.addAttribute("error", "邮箱已被注册");
            return "register";
        }

        // 创建用户
        User user = new User();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setEmail(email);
        userService.registerUser(user, password);

        model.addAttribute("success", "注册成功！请登录");
        return "register";
    }
}