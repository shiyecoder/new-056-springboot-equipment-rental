package com.ski.controller;

import com.ski.common.*;
import com.ski.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 订单：下单 / 支付 / 取消 / 查询。
 * 雪友只能看自己的订单；运营与雪具管理员可看全部（Staff 标记）。
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @SuppressWarnings("unchecked")
    @PostMapping
    @RequireRole({"skier"})
    @LogOperation(module = "订单", action = "下单")
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> gears = body.get("gears") instanceof List
                ? (List<Map<String, Object>>) body.get("gears") : null;
        return R.ok(orderService.create(UserContext.userId(),
                ParamUtil.longVal(body.get("ticketTypeId")),
                ParamUtil.date(body.get("visitDate")),
                ParamUtil.intVal(body.get("quantity")),
                gears));
    }

    @PostMapping("/{id}/pay")
    @LogOperation(module = "订单", action = "支付订单")
    public R<Map<String, Object>> pay(@PathVariable Long id) {
        boolean staff = !"skier".equals(UserContext.roleCode());
        return R.ok(orderService.pay(id, UserContext.userId(), staff));
    }

    @PostMapping("/{id}/cancel")
    @LogOperation(module = "订单", action = "取消订单")
    public R<Void> cancel(@PathVariable Long id) {
        boolean staff = !"skier".equals(UserContext.roleCode());
        orderService.cancel(id, UserContext.userId(), staff);
        return R.ok();
    }

    @GetMapping("/page")
    @RequireRole({"operator", "gear"})
    public R<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) Integer depositStatus,
                                                   @RequestParam(required = false) String visitDate) {
        return R.ok(orderService.page(page, size, keyword, status,
                ParamUtil.date(visitDate), null, depositStatus));
    }

    /** 我的订单：雪友端 */
    @GetMapping("/mine")
    public R<PageResult<Map<String, Object>>> mine(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) Integer status) {
        return R.ok(orderService.page(page, size, null, status, (LocalDate) null,
                UserContext.userId(), null));
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        Map<String, Object> d = orderService.detail(id);
        if ("skier".equals(UserContext.roleCode())
                && !String.valueOf(UserContext.userId()).equals(String.valueOf(d.get("customerId")))) {
            throw new BizException(403, "只能查看自己的订单");
        }
        return R.ok(d);
    }

    /** 取件码查单：雪具房取件台与归还台共用 */
    @GetMapping("/by-code")
    @RequireRole({"gear", "operator"})
    public R<Map<String, Object>> byCode(@RequestParam String code) {
        return R.ok(orderService.byCode(code));
    }
}
