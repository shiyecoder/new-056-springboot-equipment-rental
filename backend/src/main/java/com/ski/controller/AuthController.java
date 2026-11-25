package com.ski.controller;

import com.ski.common.R;
import com.ski.service.AuthService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 登录、退出、个人中心 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return R.ok(authService.login(str(body.get("username")), str(body.get("password"))));
    }

    @PostMapping("/register")
    public R<Map<String, Object>> register(@RequestBody Map<String, Object> body) {
        return R.ok(authService.register(str(body.get("username")), str(body.get("realName")),
                str(body.get("phone")), str(body.get("password"))));
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute("token");
        authService.logout(token == null ? null : String.valueOf(token));
        return R.ok();
    }

    @GetMapping("/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile());
    }

    @PutMapping("/password")
    public R<Void> password(@RequestBody Map<String, Object> body) {
        authService.changePassword(str(body.get("oldPassword")), str(body.get("newPassword")));
        return R.ok();
    }

    @PutMapping("/profile")
    public R<Void> updateProfile(@RequestBody Map<String, Object> body) {
        authService.updateProfile(str(body.get("realName")), str(body.get("phone")));
        return R.ok();
    }

    @PutMapping("/avatar")
    public R<String> avatar(@RequestBody Map<String, Object> body) {
        return R.ok(authService.updateAvatar(str(body.get("avatar"))));
    }

    @GetMapping("/menus")
    public R<Object> menus() {
        return R.ok(authService.profile().get("menus"));
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
