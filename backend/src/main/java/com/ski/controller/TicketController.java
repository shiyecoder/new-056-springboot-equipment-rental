package com.ski.controller;

import com.ski.common.*;
import com.ski.service.TicketService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 票务：票型维护、按日放票、余量查询（需求文档 5.3） */
@RestController
@RequestMapping("/api/ticket")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/type/page")
    @RequireRole({"operator"})
    public R<PageResult<Map<String, Object>>> typePage(@RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) Integer status,
                                                       @RequestParam(required = false) Integer period) {
        return R.ok(ticketService.typePage(page, size, keyword, status, period));
    }

    /** 前台在售票型：雪友端购票页 */
    @GetMapping("/type/on-sale")
    public R<List<Map<String, Object>>> onSale() {
        return R.ok(ticketService.onSaleTypes());
    }

    @PostMapping("/type")
    @RequireRole({"operator"})
    @LogOperation(module = "票务中心", action = "新增票型")
    public R<Long> saveType(@RequestBody Map<String, Object> body) {
        return R.ok(ticketService.saveType(body));
    }

    @PutMapping("/type/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "票务中心", action = "修改票型")
    public R<Void> updateType(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ticketService.updateType(id, body);
        return R.ok();
    }

    @PutMapping("/type/{id}/status")
    @RequireRole({"operator"})
    @LogOperation(module = "票务中心", action = "票型上架/停售")
    public R<Void> typeStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ticketService.setTypeStatus(id, ParamUtil.intVal(body.get("status")));
        return R.ok();
    }

    /** 指定日期的票型余量：date 缺省取今天 */
    @GetMapping("/stock")
    public R<List<Map<String, Object>>> stock(@RequestParam(required = false) String date) {
        return R.ok(ticketService.stockOfDate(ParamUtil.date(date)));
    }

    @GetMapping("/stock/page")
    @RequireRole({"operator"})
    public R<PageResult<Map<String, Object>>> stockPage(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String date,
                                                        @RequestParam(required = false) Long ticketTypeId) {
        return R.ok(ticketService.stockPage(page, size, ParamUtil.date(date), ticketTypeId));
    }

    /** 批量放票：区间内每天每个在售票型各放 stock 张 */
    @PostMapping("/stock/generate")
    @RequireRole({"operator"})
    @LogOperation(module = "票务中心", action = "批量放票")
    public R<Map<String, Object>> generate(@RequestBody Map<String, Object> body) {
        LocalDate start = ParamUtil.date(body.get("startDate"));
        LocalDate end = ParamUtil.date(body.get("endDate"));
        return R.ok(ticketService.generateStock(start, end, ParamUtil.intVal(body.get("stock"))));
    }

    @PutMapping("/stock/{id}")
    @RequireRole({"operator"})
    @LogOperation(module = "票务中心", action = "调整放票量")
    public R<Void> updateStock(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ticketService.updateStock(id, ParamUtil.intVal(body.get("stock")));
        return R.ok();
    }
}
