package com.ski.controller;

import com.ski.common.*;
import com.ski.service.GearService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 雪具房：装备档案、出入库、扫码取件、归还定责、报修报废 */
@RestController
@RequestMapping("/api/gear")
public class GearController {

    private final GearService gearService;

    public GearController(GearService gearService) {
        this.gearService = gearService;
    }

    @GetMapping("/page")
    @RequireRole({"gear", "operator"})
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer category,
                                                   @RequestParam(required = false) Integer status) {
        return R.ok(gearService.gearPage(page, size, keyword, category, status));
    }

    /** 前台可租清单：雪友端加租装备用 */
    @GetMapping("/rentable")
    public R<List<Map<String, Object>>> rentable() {
        return R.ok(gearService.rentable());
    }

    @PostMapping
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "新增装备")
    public R<Long> save(@RequestBody Map<String, Object> body) {
        return R.ok(gearService.saveGear(body));
    }

    @PutMapping("/{id}")
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "修改装备")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        gearService.updateGear(id, body);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "装备启用/停用")
    public R<Void> status(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        gearService.setGearStatus(id, ParamUtil.intVal(body.get("status")));
        return R.ok();
    }

    /** 入库/出库：delta 正数入库，负数出库 */
    @PutMapping("/{id}/stock")
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "装备出入库")
    public R<Map<String, Object>> stock(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return R.ok(gearService.adjustStock(id, ParamUtil.intVal(body.get("delta"))));
    }

    /** 扫码查询 */
    @GetMapping("/scan")
    @RequireRole({"gear", "operator"})
    public R<Map<String, Object>> scan(@RequestParam String code) {
        return R.ok(gearService.scan(code));
    }

    /** 取件核销 */
    @SuppressWarnings("unchecked")
    @PostMapping("/pickup")
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "扫码取件")
    public R<Map<String, Object>> pickup(@RequestBody Map<String, Object> body) {
        List<String> codes = body.get("codes") instanceof List
                ? (List<String>) body.get("codes") : null;
        return R.ok(gearService.pickup(ParamUtil.str(body.get("orderNo")), codes));
    }

    /** 归还检查与押金结算 */
    @SuppressWarnings("unchecked")
    @PostMapping("/return")
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "归还检查")
    public R<Map<String, Object>> giveBack(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> damages = body.get("damages") instanceof List
                ? (List<Map<String, Object>>) body.get("damages") : null;
        // rentalIds 为空表示整单一次性归还；客人分批归还时前端只传本次收回的件
        List<Long> rentalIds = new ArrayList<>();
        if (body.get("rentalIds") instanceof List) {
            for (Object v : (List<?>) body.get("rentalIds")) {
                Long id = ParamUtil.longVal(v);
                if (id != null) rentalIds.add(id);
            }
        }
        return R.ok(gearService.giveBack(ParamUtil.str(body.get("orderNo")), rentalIds, damages));
    }

    @GetMapping("/rental/page")
    @RequireRole({"gear", "operator"})
    public R<PageResult<Map<String, Object>>> rentalPage(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) Integer returned) {
        return R.ok(gearService.rentalPage(page, size, keyword, returned));
    }

    // ------------------------------------------------------------ 维护
    @GetMapping("/maintenance/page")
    @RequireRole({"gear", "operator"})
    public R<PageResult<Map<String, Object>>> maintPage(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Integer type) {
        return R.ok(gearService.maintPage(page, size, status, type));
    }

    @PostMapping("/maintenance")
    @RequireRole({"gear"})
    @LogOperation(module = "雪具房", action = "报修登记")
    public R<Long> report(@RequestBody Map<String, Object> body) {
        return R.ok(gearService.report(body));
    }

    @PutMapping("/maintenance/{id}/handle")
    @RequireRole({"gear", "operator"})
    @LogOperation(module = "雪具房", action = "处理报修/报废")
    public R<Void> handle(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String cost = ParamUtil.str(body.get("cost"));
        gearService.handle(id, ParamUtil.intVal(body.get("status")),
                cost == null || cost.isEmpty() ? BigDecimal.ZERO : new BigDecimal(cost),
                ParamUtil.str(body.get("remark")));
        return R.ok();
    }
}
