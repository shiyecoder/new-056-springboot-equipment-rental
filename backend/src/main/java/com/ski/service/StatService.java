package com.ski.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ski.common.Labels;
import com.ski.entity.*;
import com.ski.mapper.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 数据看板：6 个 KPI + 6 张图表，整页控制在一屏内。
 * 统计口径与运营日常报表一致：营收只算已支付及之后的状态，不含待付与已取消。
 */
@Service
public class StatService {

    private final TicketOrderMapper orderMapper;
    private final TicketStockMapper stockMapper;
    private final GearMapper gearMapper;
    private final GearMaintenanceMapper maintMapper;
    private final SlopeMapper slopeMapper;
    private final CableCarMapper cableMapper;
    private final GearRentalMapper rentalMapper;
    private final StatMapper statMapper;
    private final SlopeService slopeService;

    public StatService(TicketOrderMapper orderMapper, TicketStockMapper stockMapper, GearMapper gearMapper,
                       GearMaintenanceMapper maintMapper, SlopeMapper slopeMapper, CableCarMapper cableMapper,
                       GearRentalMapper rentalMapper, StatMapper statMapper, SlopeService slopeService) {
        this.orderMapper = orderMapper;
        this.stockMapper = stockMapper;
        this.gearMapper = gearMapper;
        this.maintMapper = maintMapper;
        this.slopeMapper = slopeMapper;
        this.cableMapper = cableMapper;
        this.rentalMapper = rentalMapper;
        this.statMapper = statMapper;
        this.slopeService = slopeService;
    }

    public Map<String, Object> dashboard() {
        LocalDate today = LocalDate.now();
        List<TicketOrder> all = orderMapper.selectList(Wrappers.<TicketOrder>lambdaQuery());
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal todayRevenue = BigDecimal.ZERO;
        int todayTickets = 0;
        int pendingPickup = 0;
        BigDecimal frozenDeposit = BigDecimal.ZERO;
        for (TicketOrder o : all) {
            boolean paid = o.getStatus() != null && o.getStatus() >= 1 && o.getStatus() <= 3;
            if (paid) {
                BigDecimal amt = (o.getTicketAmount() == null ? BigDecimal.ZERO : o.getTicketAmount())
                        .add(o.getGearAmount() == null ? BigDecimal.ZERO : o.getGearAmount());
                revenue = revenue.add(amt);
                if (today.equals(o.getVisitDate())) {
                    todayRevenue = todayRevenue.add(amt);
                    todayTickets += o.getQuantity() == null ? 0 : o.getQuantity();
                }
            }
            if (o.getStatus() != null && o.getStatus() == 1) pendingPickup++;
            if (o.getDepositStatus() != null && o.getDepositStatus() == 1) {
                frozenDeposit = frozenDeposit.add(o.getDeposit() == null ? BigDecimal.ZERO : o.getDeposit());
            }
        }
        int inPark = slopeService.inPark(today);
        Long pendingMaint = maintMapper.selectCount(Wrappers.<GearMaintenance>lambdaQuery()
                .in(GearMaintenance::getStatus, 0, 1));
        Long gearTotal = gearMapper.selectCount(Wrappers.<Gear>lambdaQuery().eq(Gear::getStatus, 1));
        int gearStock = 0;
        for (Gear g : gearMapper.selectList(Wrappers.<Gear>lambdaQuery().eq(Gear::getStatus, 1))) {
            gearStock += g.getStock() == null ? 0 : g.getStock();
        }

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("todayRevenue", todayRevenue.toPlainString());
        kpi.put("todayTickets", todayTickets);
        kpi.put("inPark", inPark);
        kpi.put("pendingPickup", pendingPickup);
        kpi.put("frozenDeposit", frozenDeposit.toPlainString());
        kpi.put("revenue", revenue.toPlainString());
        kpi.put("orderTotal", all.size());
        kpi.put("gearTotal", gearTotal);
        kpi.put("gearStock", gearStock);
        kpi.put("pendingMaint", pendingMaint);

        // 今日放票余量（按票型）
        List<Map<String, Object>> stockToday = new ArrayList<>();
        List<TicketStock> stocks = stockMapper.selectList(Wrappers.<TicketStock>lambdaQuery()
                .eq(TicketStock::getVisitDate, today));
        for (TicketStock s : stocks) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("stock", s.getStock());
            m.put("sold", s.getSold());
            stockToday.add(m);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kpi", kpi);
        data.put("charts", charts());
        data.put("slopeCrowd", slopeCrowd());
        data.put("cableQueue", cableQueue());
        data.put("stockToday", stockToday);
        return data;
    }

    /** 6 张图表的数据，前端一次拉取后本地渲染，避免看板多次请求 */
    public Map<String, Object> charts() {
        Map<String, Object> c = new LinkedHashMap<>();

        // 1 近 14 天营收趋势
        // 库里只返回「有订单的日子」，这里按连续日期轴补零，否则折线会出现断点
        Map<String, Map<String, Object>> dayMap = new HashMap<>();
        for (Map<String, Object> m : statMapper.dailyAmount(14)) {
            dayMap.put(String.valueOf(m.get("d")), m);
        }
        DateTimeFormatter md = DateTimeFormatter.ofPattern("MM-dd");
        List<String> days = new ArrayList<>();
        List<BigDecimal> amts = new ArrayList<>();
        List<Integer> qtys = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            String key = LocalDate.now().minusDays(i).format(md);
            days.add(key);
            Map<String, Object> m = dayMap.get(key);
            amts.add(m == null || m.get("amt") == null
                    ? BigDecimal.ZERO : new BigDecimal(String.valueOf(m.get("amt"))));
            qtys.add(m == null || m.get("qty") == null
                    ? 0 : Integer.parseInt(String.valueOf(m.get("qty"))));
        }
        Map<String, Object> revenue = new LinkedHashMap<>();
        revenue.put("days", days);
        revenue.put("amount", amts);
        revenue.put("qty", qtys);
        c.put("revenue", revenue);

        // 2 票型销量
        List<Map<String, Object>> types = new ArrayList<>();
        for (Map<String, Object> m : statMapper.typeSales()) {
            Map<String, Object> it = new LinkedHashMap<>();
            it.put("name", m.get("name"));
            it.put("value", m.get("qty"));
            types.add(it);
        }
        c.put("typeSales", types);

        // 3 装备品类出租占比
        List<Map<String, Object>> gearCats = new ArrayList<>();
        for (Map<String, Object> m : statMapper.gearCategory()) {
            Map<String, Object> it = new LinkedHashMap<>();
            it.put("name", Labels.gearCategory(Integer.valueOf(String.valueOf(m.get("category")))));
            it.put("value", m.get("qty"));
            gearCats.add(it);
        }
        c.put("gearCategory", gearCats);

        // 4 押金状态分布
        List<Map<String, Object>> deposits = new ArrayList<>();
        for (Map<String, Object> m : statMapper.depositStat()) {
            Map<String, Object> it = new LinkedHashMap<>();
            it.put("name", Labels.depositStatus(Integer.valueOf(String.valueOf(m.get("st")))));
            it.put("value", m.get("cnt"));
            it.put("amount", m.get("amt"));
            deposits.add(it);
        }
        c.put("deposit", deposits);

        // 5 近 7 天订单量
        Map<String, Object> cntMap = new HashMap<>();
        for (Map<String, Object> m : statMapper.weekOrders()) {
            cntMap.put(String.valueOf(m.get("d")), m.get("cnt"));
        }
        List<String> weekDays = new ArrayList<>();
        List<Integer> weekCnt = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String key = LocalDate.now().minusDays(i).format(md);
            weekDays.add(key);
            Object v = cntMap.get(key);
            weekCnt.add(v == null ? 0 : Integer.parseInt(String.valueOf(v)));
        }
        Map<String, Object> week = new LinkedHashMap<>();
        week.put("days", weekDays);
        week.put("count", weekCnt);
        c.put("week", week);

        // 6 雪道难度分布（在售雪道数量）
        List<Map<String, Object>> levels = new ArrayList<>();
        int[] buckets = new int[5];
        for (Slope s : slopeMapper.selectList(Wrappers.<Slope>lambdaQuery())) {
            int lv = s.getLevel() == null ? 1 : s.getLevel();
            if (lv >= 1 && lv <= 4) buckets[lv]++;
        }
        for (int i = 1; i <= 4; i++) {
            Map<String, Object> it = new LinkedHashMap<>();
            it.put("name", Labels.slopeLevel(i));
            it.put("value", buckets[i]);
            levels.add(it);
        }
        c.put("slopeLevel", levels);
        return c;
    }

    public Map<String, Object> slopeCrowd() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("list", slopeService.slopeList());
        m.put("inPark", slopeService.inPark(LocalDate.now()));
        return m;
    }

    public List<Map<String, Object>> cableQueue() {
        return slopeService.cableList();
    }

    /** 雪友端首页/雪场实况共用：雪道 + 缆车 + 在园人数 */
    public Map<String, Object> realtime() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("slopes", slopeService.slopeList());
        m.put("cables", slopeService.cableList());
        m.put("inPark", slopeService.inPark(LocalDate.now()));
        int open = 0;
        for (Map<String, Object> s : slopeService.slopeList()) {
            if (Integer.valueOf(1).equals(s.get("status"))) open++;
        }
        m.put("openSlopes", open);
        m.put("totalSlopes", slopeService.slopeList().size());
        return m;
    }
}
