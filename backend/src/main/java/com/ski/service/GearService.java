package com.ski.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ski.common.*;
import com.ski.entity.*;
import com.ski.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 雪具房：装备档案、出入库、扫码取件、归还检查与定责、报修报废。
 *
 * 关键业务规则（需求文档 3.4）：
 * - 装备未全部归还前不退押金 → 只有 order 下所有 rental.returned=1 才结算押金
 * - 损坏按押金比例扣除，需附照片 → damageFee>0 必须带 damagePhoto
 */
@Service
public class GearService {

    private final GearMapper gearMapper;
    private final GearRentalMapper rentalMapper;
    private final GearMaintenanceMapper maintMapper;
    private final TicketOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final OrderService orderService;

    public GearService(GearMapper gearMapper, GearRentalMapper rentalMapper,
                       GearMaintenanceMapper maintMapper, TicketOrderMapper orderMapper,
                       SysUserMapper userMapper, OrderService orderService) {
        this.gearMapper = gearMapper;
        this.rentalMapper = rentalMapper;
        this.maintMapper = maintMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.orderService = orderService;
    }

    // ------------------------------------------------------------ 装备档案
    public PageResult<Map<String, Object>> gearPage(int page, int size, String keyword,
                                                    Integer category, Integer status) {
        LambdaQueryWrapper<Gear> w = Wrappers.lambdaQuery();
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            w.and(x -> x.like(Gear::getName, k).or().like(Gear::getSkuNo, k).or().like(Gear::getSize, k));
        }
        if (category != null) w.eq(Gear::getCategory, category);
        if (status != null) w.eq(Gear::getStatus, status);
        w.orderByAsc(Gear::getCategory).orderByAsc(Gear::getId);
        Page<Gear> p = gearMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Gear g : p.getRecords()) rows.add(gearRow(g));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 前台可租装备：只下发 status=1 且有余量的，按品类分组展示 */
    public List<Map<String, Object>> rentable() {
        List<Gear> list = gearMapper.selectList(Wrappers.<Gear>lambdaQuery()
                .eq(Gear::getStatus, 1).gt(Gear::getStock, 0)
                .orderByAsc(Gear::getCategory).orderByAsc(Gear::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Gear g : list) rows.add(gearRow(g));
        return rows;
    }

    @Transactional
    public Long saveGear(Map<String, Object> b) {
        Gear g = new Gear();
        applyGear(g, b);
        if (g.getName() == null || g.getName().isBlank()) {
            throw new BizException(400, "装备名称不能为空");
        }
        if (g.getSkuNo() == null || g.getSkuNo().isBlank()) {
            throw new BizException(400, "装备编号不能为空");
        }
        Long dup = gearMapper.selectCount(Wrappers.<Gear>lambdaQuery().eq(Gear::getSkuNo, g.getSkuNo()));
        if (dup != null && dup > 0) {
            throw new BizException(400, "装备编号已存在");
        }
        if (g.getStock() == null) g.setStock(0);
        if (g.getStatus() == null) g.setStatus(1);
        g.setDeleted(0);
        gearMapper.insert(g);
        return g.getId();
    }

    @Transactional
    public void updateGear(Long id, Map<String, Object> b) {
        Gear g = gearMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "装备不存在");
        }
        applyGear(g, b);
        gearMapper.updateById(g);
    }

    @Transactional
    public void setGearStatus(Long id, Integer status) {
        Gear g = gearMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "装备不存在");
        }
        g.setStatus(status);
        gearMapper.updateById(g);
    }

    /** 入库/出库：正数加库存，负数减库存（不能减到负数） */
    @Transactional
    public Map<String, Object> adjustStock(Long id, Integer delta) {
        Gear g = gearMapper.selectById(id);
        if (g == null) {
            throw new BizException(404, "装备不存在");
        }
        if (delta == null || delta == 0) {
            throw new BizException(400, "调整数量不能为 0");
        }
        int after = g.getStock() + delta;
        if (after < 0) {
            throw new BizException(400, "库存不足，当前仅 " + g.getStock() + " 件");
        }
        g.setStock(after);
        gearMapper.updateById(g);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", g.getId());
        r.put("stock", after);
        return r;
    }

    private void applyGear(Gear g, Map<String, Object> b) {
        if (b.containsKey("skuNo")) g.setSkuNo(ParamUtil.str(b.get("skuNo")));
        if (b.containsKey("name")) g.setName(ParamUtil.str(b.get("name")));
        if (b.containsKey("category")) g.setCategory(ParamUtil.intVal(b.get("category")));
        if (b.containsKey("size")) g.setSize(ParamUtil.str(b.get("size")));
        if (b.containsKey("deposit")) g.setDeposit(decimal(b.get("deposit")));
        if (b.containsKey("rentPrice")) g.setRentPrice(decimal(b.get("rentPrice")));
        if (b.containsKey("stock")) g.setStock(ParamUtil.intVal(b.get("stock")));
        if (b.containsKey("image")) g.setImage(ParamUtil.str(b.get("image")));
        if (b.containsKey("status")) g.setStatus(ParamUtil.intVal(b.get("status")));
    }

    private BigDecimal decimal(Object o) {
        String s = ParamUtil.str(o);
        return s == null || s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s);
    }

    private Map<String, Object> gearRow(Gear g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId());
        m.put("skuNo", g.getSkuNo());
        m.put("name", g.getName());
        m.put("category", g.getCategory());
        m.put("categoryText", Labels.gearCategory(g.getCategory()));
        m.put("size", g.getSize());
        m.put("deposit", g.getDeposit() == null ? "0.00" : g.getDeposit().toPlainString());
        m.put("rentPrice", g.getRentPrice() == null ? "0.00" : g.getRentPrice().toPlainString());
        m.put("stock", g.getStock());
        m.put("image", g.getImage());
        m.put("status", g.getStatus());
        m.put("createTime", g.getCreateTime());
        return m;
    }

    // ------------------------------------------------------------ 取件
    /** 扫码查询（取件台输入取件码后调用） */
    public Map<String, Object> scan(String code) {
        return orderService.byCode(code);
    }

    /**
     * 取件核销：核对尺码与状态后把订单推进到「已取装备」。
     * codes 传入时逐件校验编号必须属于该订单，防止串单。
     */
    @Transactional
    public Map<String, Object> pickup(String orderNo, List<String> codes) {
        Map<String, Object> detail = orderService.byCode(orderNo);
        Long orderId = ParamUtil.longVal(detail.get("id"));
        TicketOrder o = orderService.mustGet(orderId);
        if (o.getStatus() == 0) {
            throw new BizException(400, "订单尚未支付，不能发放装备");
        }
        if (o.getStatus() == 2) {
            throw new BizException(400, "该订单已取过装备，请勿重复发放");
        }
        if (o.getStatus() == 3) {
            throw new BizException(400, "装备已全部归还，无需再次取件");
        }
        if (o.getStatus() == 4) {
            throw new BizException(400, "订单已取消");
        }
        List<Map<String, Object>> rentals = orderService.rentalsOf(o.getId());
        if (rentals.isEmpty()) {
            // 纯票订单：只核销票，直接完成取件
            o.setStatus(2);
            o.setPickupTime(LocalDateTime.now());
            orderMapper.updateById(o);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("orderNo", o.getOrderNo());
            r.put("ticketOnly", true);
            r.put("message", "纯雪票订单，已完成核销（无装备）");
            return r;
        }
        Set<String> provided = new HashSet<>();
        if (codes != null) {
            for (String c : codes) {
                if (c != null && !c.isBlank()) provided.add(c.trim());
            }
        }
        if (!provided.isEmpty()) {
            Set<String> belong = new HashSet<>();
            for (Map<String, Object> r : rentals) belong.add(String.valueOf(r.get("gearCode")));
            for (String c : provided) {
                if (!belong.contains(c)) {
                    throw new BizException(400, "编号 " + c + " 不属于该订单，请核对尺码与件数");
                }
            }
        }
        o.setStatus(2);
        o.setPickupTime(LocalDateTime.now());
        if (o.getDeposit() != null && o.getDeposit().compareTo(BigDecimal.ZERO) > 0) {
            o.setDepositStatus(1);
        }
        orderMapper.updateById(o);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("orderNo", o.getOrderNo());
        r.put("ticketOnly", false);
        r.put("count", rentals.size());
        r.put("message", "取件成功，共发放 " + rentals.size() + " 件装备");
        return r;
    }

    /**
     * 归还检查：逐件登记损坏情况，全部归还后结算押金。
     * damages 形如 [{rentalId: 12, damageFee: 150, damageNote: "板刃卷边", damagePhoto: "/uploads/..."}]
     * rentalIds 为本次实际归还的件；传空表示整单一次性归还（客人分批还时按件传）。
     */
    @Transactional
    public Map<String, Object> giveBack(String orderNo, List<Long> rentalIds, List<Map<String, Object>> damages) {
        Map<String, Object> detail = orderService.byCode(orderNo);
        Long orderId = ParamUtil.longVal(detail.get("id"));
        TicketOrder o = orderService.mustGet(orderId);
        if (o.getStatus() != 2) {
            throw new BizException(400, "订单当前状态为「" + Labels.orderStatus(o.getStatus()) + "」，只有已取装备的订单可以归还");
        }
        Set<Long> picking = rentalIds == null ? new HashSet<>() : new HashSet<>(rentalIds);
        Map<Long, Map<String, Object>> damageMap = new HashMap<>();
        BigDecimal totalDamage = BigDecimal.ZERO;
        if (damages != null) {
            for (Map<String, Object> d : damages) {
                Long rentalId = ParamUtil.longVal(d.get("rentalId"));
                if (rentalId == null) continue;
                if (!picking.isEmpty() && !picking.contains(rentalId)) continue;
                BigDecimal fee = decimal(d.get("damageFee"));
                String note = ParamUtil.str(d.get("damageNote"));
                String photo = ParamUtil.str(d.get("damagePhoto"));
                if (fee.compareTo(BigDecimal.ZERO) > 0 && (photo == null || photo.isBlank())) {
                    throw new BizException(400, "有损坏赔偿必须上传现场照片（需求文档 3.4-3）");
                }
                if (fee.compareTo(BigDecimal.ZERO) > 0 && (note == null || note.isBlank())) {
                    throw new BizException(400, "请填写损坏说明");
                }
                if (fee.compareTo(o.getDeposit() == null ? BigDecimal.ZERO : o.getDeposit()) > 0) {
                    throw new BizException(400, "损坏赔偿不能超过押金总额");
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("fee", fee);
                m.put("note", note);
                m.put("photo", photo);
                damageMap.put(rentalId, m);
                totalDamage = totalDamage.add(fee);
            }
        }

        LocalDateTime now = LocalDateTime.now();
        List<GearRental> list = rentalMapper.selectList(Wrappers.<GearRental>lambdaQuery()
                .eq(GearRental::getOrderId, o.getId()));
        int returnedNow = 0;
        for (GearRental r : list) {
            if (r.getReturned() != null && r.getReturned() == 1) continue;
            // 指定了本次归还的件时，只处理选中的那些，其余继续挂账
            if (!picking.isEmpty() && !picking.contains(r.getId())) continue;
            Map<String, Object> d = damageMap.get(r.getId());
            r.setReturned(1);
            r.setReturnTime(now);
            r.setDamageFee(d == null ? BigDecimal.ZERO : (BigDecimal) d.get("fee"));
            r.setDamageNote(d == null ? null : (String) d.get("note"));
            r.setDamagePhoto(d == null ? null : (String) d.get("photo"));
            rentalMapper.updateById(r);
            returnedNow++;
            // 归还即回补库存，物品重新变成可租状态
            Gear g = gearMapper.selectById(r.getGearId());
            if (g != null) {
                g.setStock(g.getStock() + r.getQuantity());
                gearMapper.updateById(g);
            }
        }

        if (returnedNow == 0) {
            throw new BizException(400, "本次没有可归还的件，请勾选实际收回的装备");
        }

        // 未全部归还前不退押金（需求文档 3.4-2）
        Long left = rentalMapper.selectCount(Wrappers.<GearRental>lambdaQuery()
                .eq(GearRental::getOrderId, o.getId()).eq(GearRental::getReturned, 0));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("returnedNow", returnedNow);
        r.put("pendingCount", left == null ? 0 : left);
        if (left != null && left > 0) {
            o.setStatus(2);
            orderMapper.updateById(o);
            r.put("settled", false);
            r.put("message", "已收回 " + returnedNow + " 件，还有 " + left + " 件未归还，押金继续冻结");
            return r;
        }

        BigDecimal deposit = o.getDeposit() == null ? BigDecimal.ZERO : o.getDeposit();
        BigDecimal refund = deposit.subtract(totalDamage);
        if (refund.compareTo(BigDecimal.ZERO) < 0) refund = BigDecimal.ZERO;
        o.setStatus(3);
        o.setReturnTime(now);
        o.setDamageFee(totalDamage);
        o.setDepositRefund(refund);
        o.setDepositStatus(totalDamage.compareTo(BigDecimal.ZERO) > 0 ? 3 : 2);
        orderMapper.updateById(o);

        r.put("settled", true);
        r.put("deposit", deposit.toPlainString());
        r.put("damageFee", totalDamage.toPlainString());
        r.put("refund", refund.toPlainString());
        r.put("depositStatus", Labels.depositStatus(o.getDepositStatus()));
        r.put("message", totalDamage.compareTo(BigDecimal.ZERO) > 0
                ? "全部归还，扣损 " + totalDamage.toPlainString() + " 元，退还押金 " + refund.toPlainString() + " 元"
                : "全部归还，押金 " + refund.toPlainString() + " 元已全额解冻");
        return r;
    }

    // ------------------------------------------------------------ 租用记录
    public PageResult<Map<String, Object>> rentalPage(int page, int size, String keyword, Integer returned) {
        LambdaQueryWrapper<GearRental> w = Wrappers.lambdaQuery();
        if (returned != null) w.eq(GearRental::getReturned, returned);
        w.orderByDesc(GearRental::getId);
        Page<GearRental> p = rentalMapper.selectPage(new Page<>(page, size), w);
        Map<Long, Gear> gears = new HashMap<>();
        for (Gear g : gearMapper.selectList(null)) gears.put(g.getId(), g);
        Map<Long, TicketOrder> orders = new HashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (GearRental r : p.getRecords()) {
            TicketOrder o = orders.get(r.getOrderId());
            if (o == null) {
                o = orderMapper.selectById(r.getOrderId());
                if (o != null) orders.put(o.getId(), o);
            }
            Gear g = gears.get(r.getGearId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("orderId", r.getOrderId());
            m.put("orderNo", o == null ? "—" : o.getOrderNo());
            m.put("customerName", o == null ? "—" : nameOf(o.getCustomerId()));
            m.put("visitDate", o == null || o.getVisitDate() == null ? null : o.getVisitDate().toString());
            m.put("orderStatus", o == null ? null : o.getStatus());
            m.put("orderStatusText", o == null ? "—" : Labels.orderStatus(o.getStatus()));
            m.put("gearCode", r.getGearCode());
            m.put("gearName", g == null ? "—" : g.getName());
            m.put("categoryText", g == null ? "—" : Labels.gearCategory(g.getCategory()));
            m.put("size", g == null ? "—" : g.getSize());
            m.put("image", g == null ? null : g.getImage());
            m.put("quantity", r.getQuantity());
            m.put("returned", r.getReturned());
            m.put("damageFee", r.getDamageFee() == null ? "0.00" : r.getDamageFee().toPlainString());
            m.put("damageNote", r.getDamageNote());
            m.put("damagePhoto", r.getDamagePhoto());
            m.put("returnTime", r.getReturnTime());
            m.put("createTime", r.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    private String nameOf(Long userId) {
        SysUser u = userMapper.selectById(userId);
        return u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName());
    }

    // ------------------------------------------------------------ 报修与报废
    public PageResult<Map<String, Object>> maintPage(int page, int size, Integer status, Integer type) {
        LambdaQueryWrapper<GearMaintenance> w = Wrappers.lambdaQuery();
        if (status != null) w.eq(GearMaintenance::getStatus, status);
        if (type != null) w.eq(GearMaintenance::getType, type);
        w.orderByAsc(GearMaintenance::getStatus).orderByDesc(GearMaintenance::getReportTime);
        Page<GearMaintenance> p = maintMapper.selectPage(new Page<>(page, size), w);
        Map<Long, Gear> gears = new HashMap<>();
        for (Gear g : gearMapper.selectList(null)) gears.put(g.getId(), g);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (GearMaintenance m : p.getRecords()) {
            Gear g = gears.get(m.getGearId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("gearId", m.getGearId());
            row.put("gearName", g == null ? "—" : g.getName());
            row.put("gearSku", g == null ? "—" : g.getSkuNo());
            row.put("gearSize", g == null ? "—" : g.getSize());
            row.put("categoryText", g == null ? "—" : Labels.gearCategory(g.getCategory()));
            row.put("image", g == null ? null : g.getImage());
            row.put("type", m.getType());
            row.put("typeText", Labels.maintType(m.getType()));
            row.put("quantity", m.getQuantity());
            row.put("reason", m.getReason());
            row.put("status", m.getStatus());
            row.put("statusText", Labels.maintStatus(m.getStatus()));
            row.put("photo", m.getPhoto());
            row.put("reportByName", m.getReportBy() == null ? "—" : nameOf(m.getReportBy()));
            row.put("handleByName", m.getHandleBy() == null ? "—" : nameOf(m.getHandleBy()));
            row.put("reportTime", m.getReportTime());
            row.put("finishTime", m.getFinishTime());
            row.put("cost", m.getCost() == null ? "0.00" : m.getCost().toPlainString());
            rows.add(row);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 报修/报废登记，报修人取当前登录人 */
    @Transactional
    public Long report(Map<String, Object> b) {
        Long gearId = ParamUtil.longVal(b.get("gearId"));
        Gear g = gearId == null ? null : gearMapper.selectById(gearId);
        if (g == null) {
            throw new BizException(400, "请选择装备");
        }
        String reason = ParamUtil.str(b.get("reason"));
        if (reason == null || reason.isBlank()) {
            throw new BizException(400, "请填写故障描述");
        }
        Integer qty = ParamUtil.intVal(b.get("quantity"), 1);
        if (qty <= 0 || qty > g.getStock() + 999) {
            throw new BizException(400, "数量不正确");
        }
        GearMaintenance m = new GearMaintenance();
        m.setGearId(gearId);
        m.setType(ParamUtil.intVal(b.get("type"), 1));
        m.setQuantity(qty);
        m.setReason(reason);
        m.setStatus(0);
        m.setPhoto(ParamUtil.str(b.get("photo")));
        m.setReportBy(UserContext.userId());
        m.setReportTime(LocalDateTime.now());
        m.setCost(BigDecimal.ZERO);
        maintMapper.insert(m);
        return m.getId();
    }

    /**
     * 处理维护单：0 待处理 → 1 维修中 → 2 已完成；报废走 3。
     * 报废时把对应件数从可租库存中永久扣减，避免继续对外出租。
     */
    @Transactional
    public void handle(Long id, Integer status, BigDecimal cost, String remark) {
        GearMaintenance m = maintMapper.selectById(id);
        if (m == null) {
            throw new BizException(404, "维护单不存在");
        }
        if (status == null || status < 0 || status > 3) {
            throw new BizException(400, "处理状态不正确");
        }
        if (m.getStatus() != null && m.getStatus() == 3) {
            throw new BizException(400, "该单已报废结案");
        }
        if (m.getStatus() != null && m.getStatus() == 2 && status == 2) {
            throw new BizException(400, "该单已完成，无需重复处理");
        }
        if (status == 3) {
            Gear g = gearMapper.selectById(m.getGearId());
            if (g != null) {
                int after = Math.max(0, g.getStock() - m.getQuantity());
                g.setStock(after);
                if (after == 0) g.setStatus(0);
                gearMapper.updateById(g);
            }
        }
        m.setStatus(status);
        m.setHandleBy(UserContext.userId());
        if (status == 2 || status == 3) {
            m.setFinishTime(LocalDateTime.now());
            m.setCost(cost == null ? BigDecimal.ZERO : cost);
        }
        maintMapper.updateById(m);
    }
}
