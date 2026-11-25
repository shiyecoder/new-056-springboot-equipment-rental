package com.ski.controller;

import com.ski.common.LogOperation;
import com.ski.common.PageResult;
import com.ski.common.R;
import com.ski.common.RequireRole;
import com.ski.service.SystemService;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 系统管理：用户、角色、菜单、字典、日志 */
@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    // ---------------------------------------------------------------- 用户
    @GetMapping("/user/page")
    @RequireRole({"operator"})
    public R<PageResult<Map<String, Object>>> userPage(@RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String roleCode,
                                                       @RequestParam(required = false) Integer status) {
        return R.ok(systemService.userPage(page, size, keyword, roleCode, status));
    }

    @PostMapping("/user")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "新增用户")
    public R<Long> saveUser(@RequestBody Map<String, Object> body) {
        return R.ok(systemService.saveUser(body));
    }

    @PutMapping("/user/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "修改用户")
    public R<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateUser(id, body);
        return R.ok();
    }

    @PutMapping("/user/{id}/status")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "启用/禁用用户")
    public R<Void> userStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.setUserStatus(id, body.get("status") == null ? 1
                : Integer.valueOf(String.valueOf(body.get("status"))));
        return R.ok();
    }

    @PutMapping("/user/{id}/reset")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "重置密码")
    public R<Void> reset(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.resetPassword(id, body.get("password") == null ? null : String.valueOf(body.get("password")));
        return R.ok();
    }

    // ---------------------------------------------------------------- 角色
    @GetMapping("/role/list")
    public R<List<Map<String, Object>>> roleList() {
        return R.ok(systemService.roleList());
    }

    @PostMapping("/role")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "新增角色")
    public R<Void> saveRole(@RequestBody Map<String, Object> body) {
        systemService.saveRole(body);
        return R.ok();
    }

    @PutMapping("/role/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "修改角色")
    public R<Void> updateRole(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.updateRole(id, body);
        return R.ok();
    }

    /** 为角色分配菜单 */
    @PutMapping("/role/{id}/menus")
    @RequireRole({"operator"})
    @LogOperation(module = "系统", action = "分配菜单")
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("menuIds");
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) {
                if (o != null) {
                    ids.add(Long.valueOf(String.valueOf(o)));
                }
            }
        }
        systemService.assignMenus(id, ids);
        return R.ok();
    }

    // ---------------------------------------------------------------- 菜单
    @GetMapping("/menu/list")
    public R<List<Map<String, Object>>> menuList() {
        return R.ok(systemService.menuList());
    }

    @GetMapping("/menu/tree")
    @RequireRole({"operator"})
    public R<List<Map<String, Object>>> menuTree() {
        return R.ok(systemService.menuTree());
    }

    // ---------------------------------------------------------------- 字典与日志
    @GetMapping("/dict/list")
    public R<List<Map<String, Object>>> dictList(@RequestParam(required = false) String type) {
        return R.ok(systemService.dictList(type));
    }

    @GetMapping("/log/page")
    @RequireRole({"operator"})
    public R<PageResult<Map<String, Object>>> logPage(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size,
                                                      @RequestParam(required = false) String module,
                                                      @RequestParam(required = false) String keyword) {
        return R.ok(systemService.logPage(page, size, module, keyword));
    }
}
