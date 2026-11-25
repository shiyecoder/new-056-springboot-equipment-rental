package com.ski.controller;

import com.ski.common.*;
import com.ski.service.SlopeService;
import com.ski.service.StatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 雪场运营：雪道状态、拥挤度、缆车调度 */
@RestController
@RequestMapping("/api/slope")
public class SlopeController {

    private final SlopeService slopeService;
    private final StatService statService;

    public SlopeController(SlopeService slopeService, StatService statService) {
        this.slopeService = slopeService;
        this.statService = statService;
    }

    @GetMapping("/list")
    public R<List<Map<String, Object>>> list() {
        return R.ok(slopeService.slopeList());
    }

    /** 需求文档 5.3 约定的入口路径，与 /list 等价 */
    @GetMapping("/status")
    public R<List<Map<String, Object>>> status() {
        return R.ok(slopeService.slopeList());
    }

    /** 雪场实况：雪道 + 缆车 + 在园人数，雪友端首页与实况页共用 */
    @GetMapping("/realtime")
    public R<Map<String, Object>> realtime() {
        return R.ok(statService.realtime());
    }

    @PutMapping("/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "雪场运营", action = "调整雪道状态")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        slopeService.updateSlope(id, body);
        return R.ok();
    }

    /** 按在园人数重算拥挤度 */
    @PostMapping("/refresh-crowd")
    @RequireRole({"operator"})
    @LogOperation(module = "雪场运营", action = "重算拥挤度")
    public R<Map<String, Object>> refresh() {
        return R.ok(slopeService.refreshCrowd());
    }

    @GetMapping("/cable/list")
    public R<List<Map<String, Object>>> cables() {
        return R.ok(slopeService.cableList());
    }

    @PutMapping("/cable/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "雪场运营", action = "调整缆车调度")
    public R<Void> updateCable(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        slopeService.updateCable(id, body);
        return R.ok();
    }
}
