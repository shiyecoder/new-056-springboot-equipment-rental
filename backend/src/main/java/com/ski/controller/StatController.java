package com.ski.controller;

import com.ski.common.R;
import com.ski.common.RequireRole;
import com.ski.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 数据看板：运营总览与图表数据 */
@RestController
@RequestMapping("/api/stat")
public class StatController {

    private final StatService statService;

    public StatController(StatService statService) {
        this.statService = statService;
    }

    @GetMapping("/dashboard")
    @RequireRole({"operator"})
    public R<Map<String, Object>> dashboard() {
        return R.ok(statService.dashboard());
    }

    @GetMapping("/charts")
    @RequireRole({"operator"})
    public R<Map<String, Object>> charts() {
        return R.ok(statService.charts());
    }
}
