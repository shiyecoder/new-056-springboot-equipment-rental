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
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 订单：票 + 装备的组合下单、支付、取消。
 *
 * 库存约定（与需求文档 1.4 核心流程一致）：
 * - 下单即预占：ticket_stock.sold += 票数，gear.stock -= 租用件数
 * - 取消/归还释放：sold 回退、gear.stock 回补
 * - 押金在下单时累加，支付成功那一刻冻结（deposit_status 0 → 1）
 */
@Service
public class OrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final TicketOrderMapper orderMapper;
    private final TicketStockMapper stockMapper;
    private final TicketTypeMapper typeMapper;
    private final GearMapper gearMapper;
    private final GearRentalMapper rentalMapper;
    private final SysUserMapper userMapper;

    public OrderService(TicketOrderMapper orderMapper, TicketStockMapper stockMapper,
                        TicketTypeMapper typeMapper, GearMapper gearMapper,
                        GearRentalMapper rentalMapper, SysUserMapper userMapper) {
        this.orderMapper = orderMapper;
        this.stockMapper = stockMapper;
        this.typeMapper = typeMapper;
        this.gearMapper = gearMapper;
        this.rentalMapper = rentalMapper;
        this.userMapper = userMapper;
    }

    /**
     * 下单。gears 形如 [{gearId: 1, quantity: 2}]，可空（只买票）。
     * 返回订单号、押金、取件码，前端据此渲染支付页与取件凭证。
     */
    @Transactional
    public Map<String, Object> create(Long customerId, Long ticketTypeId, LocalDate visitDate,
                                      Integer quantity, List<Map<String, Object>> gears) {
        if (ticketTypeId == null) {
            throw new BizException(400, "请选择票型");
        }
        if (visitDate == null) {
            throw new BizException(400, "请选择游玩日期");
        }
        if (visitDate.isBefore(LocalDate.now())) {
            throw new BizException(400, "雪票按日期限用，不能购买已过去的日期");
        }
        int qty = quantity == null || quantity <= 0 ? 1 : quantity;
        if (qty > 10) {
            throw new BizException(400, "单笔最多购买 10 张雪票");
        }
        TicketType type = typeMapper.selectById(ticketTypeId);
        if (type == null || type.getStatus() == null || type.getStatus() != 1) {
            throw new BizException(400, "该票型已停售");
        }
        // 每日库存校验：售完即止
        TicketStock stock = stockMapper.selectOne(Wrappers.<TicketStock>lambdaQuery()
                .eq(TicketStock::getTicketTypeId, ticketTypeId)
                .eq(TicketStock::getVisitDate, visitDate).last("limit 1"));
        if (stock == null) {
            throw new BizException(400, "所选日期尚未放票，请换一天或等雪场放票");
        }
        int remain = stock.getStock() - (stock.getSold() == null ? 0 : stock.getSold());
        if (remain < qty) {
            throw new BizException(400, "该日期余票不足，仅剩 " + Math.max(0, remain) + " 张");
        }

        BigDecimal ticketAmount = type.getPrice().multiply(BigDecimal.valueOf(qty));
        BigDecimal gearAmount = BigDecimal.ZERO;
        BigDecimal deposit = BigDecimal.ZERO;

        // 先把装备逐条校验，避免边写库边失败
        List<Map<String, Object>> gearLines = new ArrayList<>();
        if (gears != null) {
            for (Map<String, Object> g : gears) {
                Long gearId = ParamUtil.longVal(g.get("gearId"));
                Integer gq = ParamUtil.intVal(g.get("quantity"), 1);
                if (gearId == null || gq == null || gq <= 0) {
                    continue;
                }
                Gear gear = gearMapper.selectById(gearId);
                if (gear == null || gear.getStatus() == null || gear.getStatus() != 1) {
                    throw new BizException(400, "所选装备已下架，请重新选择");
                }
                if (gear.getStock() < gq) {
                    throw new BizException(400, "「" + gear.getName() + " " + gear.getSize() + "」库存不足，仅剩 "
                            + gear.getStock() + " 件");
                }
                gearAmount = gearAmount.add(gear.getRentPrice().multiply(BigDecimal.valueOf(gq)));
                deposit = deposit.add(gear.getDeposit().multiply(BigDecimal.valueOf(gq)));
                Map<String, Object> line = new LinkedHashMap<>();
                line.put("gear", gear);
                line.put("quantity", gq);
                gearLines.add(line);
            }
        }

        TicketOrder o = new TicketOrder();
        o.setOrderNo(nextOrderNo());
        o.setCustomerId(customerId);
        o.setVisitDate(visitDate);
        o.setTicketTypeId(ticketTypeId);
        o.setQuantity(qty);
        o.setTicketAmount(ticketAmount);
        o.setGearAmount(gearAmount);
        o.setDeposit(deposit);
        o.setDamageFee(BigDecimal.ZERO);
        o.setDepositRefund(BigDecimal.ZERO);
        o.setDepositStatus(0);
        o.setStatus(0);
        o.setPickupCode(nextPickupCode());
        o.setDeleted(0);
        orderMapper.insert(o);

        int seq = 0;
        for (Map<String, Object> line : gearLines) {
            Gear gear = (Gear) line.get("gear");
            Integer gq = (Integer) line.get("quantity");
            // 逐件记录：一件一行 gear_code，归还时按件定责
            for (int i = 1; i <= gq; i++) {
                seq++;
                GearRental r = new GearRental();
                r.setOrderId(o.getId());
                r.setGearId(gear.getId());
                // 件编号与种子数据同口径：G + 5 位订单序号 + 件序，短且便于现场核对
                r.setGearCode("G" + String.format("%05d", o.getId()) + "-" + String.format("%02d", seq));
                r.setQuantity(1);
                r.setReturned(0);
                r.setDamageFee(BigDecimal.ZERO);
                rentalMapper.insert(r);
            }
            gear.setStock(gear.getStock() - gq);
            gearMapper.updateById(gear);
        }

        stock.setSold((stock.getSold() == null ? 0 : stock.getSold()) + qty);
        stockMapper.updateById(stock);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", o.getId());
        r.put("orderNo", o.getOrderNo());
        r.put("ticketAmount", o.getTicketAmount().toPlainString());
        r.put("gearAmount", o.getGearAmount().toPlainString());
        r.put("deposit", o.getDeposit().toPlainString());
        r.put("totalAmount", o.getTicketAmount().add(o.getGearAmount()).add(o.getDeposit()).toPlainString());
        r.put("pickupCode", o.getPickupCode());
        return r;
    }

    /** 支付：待付 → 已付，同时冻结押金（需求 1.4-3） */
    @Transactional
    public Map<String, Object> pay(Long id, Long customerId, boolean staff) {
        TicketOrder o = mustGet(id);
        if (!staff && !o.getCustomerId().equals(customerId)) {
            throw new BizException(403, "只能支付自己的订单");
        }
        if (o.getStatus() != 0) {
            throw new BizException(400, "订单当前状态为「" + Labels.orderStatus(o.getStatus()) + "」，不能重复支付");
        }
        if (o.getVisitDate().isBefore(LocalDate.now())) {
            throw new BizException(400, "游玩日期已过，票已作废");
        }
        o.setStatus(1);
        o.setPayTime(LocalDateTime.now());
        o.setDepositStatus(o.getDeposit() != null && o.getDeposit().compareTo(BigDecimal.ZERO) > 0 ? 1 : 0);
        orderMapper.updateById(o);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("orderNo", o.getOrderNo());
        r.put("payTime", o.getPayTime());
        r.put("depositStatus", Labels.depositStatus(o.getDepositStatus()));
        r.put("pickupCode", o.getPickupCode());
        return r;
    }

    /**
     * 取消：释放预占的票与装备。已取装备的订单不能取消，必须先归还。
     * 游玩日期已过的订单按「过期作废」处理，也不允许取消退票。
     */
    @Transactional
    public void cancel(Long id, Long customerId, boolean staff) {
        TicketOrder o = mustGet(id);
        if (!staff && !o.getCustomerId().equals(customerId)) {
            throw new BizException(403, "只能取消自己的订单");
        }
        if (o.getStatus() == 4) {
            throw new BizException(400, "订单已取消");
        }
        if (o.getStatus() == 3) {
            throw new BizException(400, "订单已归还，不能取消");
        }
        if (o.getStatus() == 2) {
            throw new BizException(400, "装备已取出，请先到雪具房归还后再处理");
        }
        if (o.getVisitDate().isBefore(LocalDate.now())) {
            throw new BizException(400, "游玩日期已过，雪票按日期限用作废，不能取消");
        }
        // 回退库存
        TicketStock stock = stockMapper.selectOne(Wrappers.<TicketStock>lambdaQuery()
                .eq(TicketStock::getTicketTypeId, o.getTicketTypeId())
                .eq(TicketStock::getVisitDate, o.getVisitDate()).last("limit 1"));
        if (stock != null) {
            stock.setSold(Math.max(0, (stock.getSold() == null ? 0 : stock.getSold()) - o.getQuantity()));
            stockMapper.updateById(stock);
        }
        for (GearRental r : rentalMapper.selectList(Wrappers.<GearRental>lambdaQuery()
                .eq(GearRental::getOrderId, o.getId()))) {
            if (r.getReturned() != null && r.getReturned() == 0) {
                Gear g = gearMapper.selectById(r.getGearId());
                if (g != null) {
                    g.setStock(g.getStock() + r.getQuantity());
                    gearMapper.updateById(g);
                }
            }
        }
        o.setStatus(4);
        o.setCancelTime(LocalDateTime.now());
        o.setDepositStatus(0);
        orderMapper.updateById(o);
    }

    // ------------------------------------------------------------ 查询
    public PageResult<Map<String, Object>> page(int page, int size, String keyword, Integer status,
                                                LocalDate visitDate, Long customerId, Integer depositStatus) {
        LambdaQueryWrapper<TicketOrder> w = Wrappers.lambdaQuery();
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            w.and(x -> x.like(TicketOrder::getOrderNo, k).or().like(TicketOrder::getPickupCode, k));
        }
        if (status != null) w.eq(TicketOrder::getStatus, status);
        if (depositStatus != null) w.eq(TicketOrder::getDepositStatus, depositStatus);
        if (visitDate != null) w.eq(TicketOrder::getVisitDate, visitDate);
        if (customerId != null) w.eq(TicketOrder::getCustomerId, customerId);
        w.orderByDesc(TicketOrder::getId);
        Page<TicketOrder> p = orderMapper.selectPage(new Page<>(page, size), w);
        return PageResult.of(rows(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> detail(Long id) {
        TicketOrder o = mustGet(id);
        Map<String, Object> m = row(o);
        m.put("rentals", rentalsOf(o.getId()));
        return m;
    }

    /** 雪具房扫码查询：凭取件码或订单号带出订单与逐件清单 */
    public Map<String, Object> byCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(400, "请输入取件码或订单号");
        }
        String k = code.trim();
        TicketOrder o = orderMapper.selectOne(Wrappers.<TicketOrder>lambdaQuery()
                .and(x -> x.eq(TicketOrder::getPickupCode, k).or().eq(TicketOrder::getOrderNo, k))
                .orderByDesc(TicketOrder::getId).last("limit 1"));
        if (o == null) {
            throw new BizException(404, "没有找到该取件码对应的订单");
        }
        Map<String, Object> m = row(o);
        m.put("rentals", rentalsOf(o.getId()));
        m.put("canPickup", o.getStatus() == 1);
        String tip = "";
        if (o.getStatus() == 0) tip = "订单尚未支付，请先引导客人完成支付";
        if (o.getStatus() == 2) tip = "该订单已取过装备，请勿重复发放";
        if (o.getStatus() == 3) tip = "装备已全部归还";
        if (o.getStatus() == 4) tip = "订单已取消";
        if (o.getStatus() == 1 && o.getVisitDate().isBefore(LocalDate.now())) tip = "游玩日期已过，票已作废，请核实后再处理";
        m.put("tip", tip);
        return m;
    }

    public List<Map<String, Object>> rentalsOf(Long orderId) {
        List<GearRental> list = rentalMapper.selectList(Wrappers.<GearRental>lambdaQuery()
                .eq(GearRental::getOrderId, orderId).orderByAsc(GearRental::getId));
        Set<Long> gearIds = new HashSet<>();
        for (GearRental r : list) gearIds.add(r.getGearId());
        Map<Long, Gear> gears = new HashMap<>();
        if (!gearIds.isEmpty()) {
            for (Gear g : gearMapper.selectBatchIds(gearIds)) gears.put(g.getId(), g);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (GearRental r : list) {
            Gear g = gears.get(r.getGearId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("gearId", r.getGearId());
            m.put("gearCode", r.getGearCode());
            m.put("gearName", g == null ? "—" : g.getName());
            m.put("category", g == null ? null : Labels.gearCategory(g.getCategory()));
            m.put("size", g == null ? null : g.getSize());
            m.put("skuNo", g == null ? null : g.getSkuNo());
            m.put("image", g == null ? null : g.getImage());
            m.put("rentPrice", g == null ? "0.00" : g.getRentPrice().toPlainString());
            m.put("deposit", g == null ? "0.00" : g.getDeposit().toPlainString());
            m.put("quantity", r.getQuantity());
            m.put("returned", r.getReturned());
            m.put("damageFee", r.getDamageFee() == null ? "0.00" : r.getDamageFee().toPlainString());
            m.put("damageNote", r.getDamageNote());
            m.put("damagePhoto", r.getDamagePhoto());
            m.put("returnTime", r.getReturnTime());
            rows.add(m);
        }
        return rows;
    }

    private List<Map<String, Object>> rows(List<TicketOrder> list) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TicketOrder o : list) rows.add(row(o));
        return rows;
    }

    private Map<String, Object> row(TicketOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("customerId", o.getCustomerId());
        SysUser u = userMapper.selectById(o.getCustomerId());
        m.put("customerName", u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName()));
        m.put("customerPhone", u == null ? "" : u.getPhone());
        m.put("customerAvatar", u == null ? null : u.getAvatar());
        m.put("visitDate", o.getVisitDate() == null ? null : o.getVisitDate().toString());
        TicketType t = typeMapper.selectById(o.getTicketTypeId());
        m.put("ticketTypeId", o.getTicketTypeId());
        m.put("ticketTypeName", t == null ? "—" : t.getName());
        m.put("periodText", t == null ? "—" : Labels.ticketPeriod(t.getPeriod()));
        m.put("quantity", o.getQuantity());
        m.put("ticketAmount", o.getTicketAmount() == null ? "0.00" : o.getTicketAmount().toPlainString());
        m.put("gearAmount", o.getGearAmount() == null ? "0.00" : o.getGearAmount().toPlainString());
        m.put("deposit", o.getDeposit() == null ? "0.00" : o.getDeposit().toPlainString());
        m.put("damageFee", o.getDamageFee() == null ? "0.00" : o.getDamageFee().toPlainString());
        m.put("depositRefund", o.getDepositRefund() == null ? "0.00" : o.getDepositRefund().toPlainString());
        m.put("totalAmount", (o.getTicketAmount() == null ? BigDecimal.ZERO : o.getTicketAmount())
                .add(o.getGearAmount() == null ? BigDecimal.ZERO : o.getGearAmount())
                .add(o.getDeposit() == null ? BigDecimal.ZERO : o.getDeposit()).toPlainString());
        m.put("depositStatus", o.getDepositStatus());
        m.put("depositStatusText", Labels.depositStatus(o.getDepositStatus()));
        m.put("status", o.getStatus());
        m.put("statusText", Labels.orderStatus(o.getStatus()));
        m.put("pickupCode", o.getPickupCode());
        m.put("payTime", o.getPayTime());
        m.put("pickupTime", o.getPickupTime());
        m.put("returnTime", o.getReturnTime());
        m.put("cancelTime", o.getCancelTime());
        m.put("remark", o.getRemark());
        m.put("createTime", o.getCreateTime());
        return m;
    }

    public TicketOrder mustGet(Long id) {
        TicketOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        return o;
    }

    /** 订单号：SK + yyyyMMddHHmmss + 3 位随机，保证同秒并发不撞 */
    private String nextOrderNo() {
        String base = "SK" + LocalDateTime.now().format(NO_FMT);
        for (int i = 0; i < 5; i++) {
            String no = base + String.format("%03d", new Random().nextInt(1000));
            Long c = orderMapper.selectCount(Wrappers.<TicketOrder>lambdaQuery()
                    .eq(TicketOrder::getOrderNo, no));
            if (c == null || c == 0) return no;
        }
        throw new BizException(500, "下单繁忙，请重试");
    }

    /** 取件码：8 位数字，避开已用编号 */
    private String nextPickupCode() {
        Random r = new Random();
        for (int i = 0; i < 20; i++) {
            String code = String.valueOf(10000000 + r.nextInt(89999999));
            Long c = orderMapper.selectCount(Wrappers.<TicketOrder>lambdaQuery()
                    .eq(TicketOrder::getPickupCode, code));
            if (c == null || c == 0) return code;
        }
        throw new BizException(500, "取件码生成失败，请重试");
    }
}
