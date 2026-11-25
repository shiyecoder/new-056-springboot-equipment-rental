package com.ski.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ski.common.BizException;
import com.ski.common.Labels;
import com.ski.common.PageResult;
import com.ski.common.ParamUtil;
import com.ski.entity.TicketStock;
import com.ski.entity.TicketType;
import com.ski.mapper.TicketStockMapper;
import com.ski.mapper.TicketTypeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 票务：票型维护、按日放票、按日期查余量。
 * 库存口径：remain = stock - sold，售完即止；过期日期不再对外出售（需求文档 3.4-1）。
 */
@Service
public class TicketService {

    private final TicketTypeMapper typeMapper;
    private final TicketStockMapper stockMapper;

    public TicketService(TicketTypeMapper typeMapper, TicketStockMapper stockMapper) {
        this.typeMapper = typeMapper;
        this.stockMapper = stockMapper;
    }

    // ------------------------------------------------------------ 票型
    public PageResult<Map<String, Object>> typePage(int page, int size, String keyword,
                                                    Integer status, Integer period) {
        LambdaQueryWrapper<TicketType> w = Wrappers.lambdaQuery();
        if (keyword != null && !keyword.isBlank()) {
            w.like(TicketType::getName, keyword.trim());
        }
        if (status != null) {
            w.eq(TicketType::getStatus, status);
        }
        if (period != null) {
            w.eq(TicketType::getPeriod, period);
        }
        w.orderByDesc(TicketType::getSort).orderByAsc(TicketType::getId);
        Page<TicketType> p = typeMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TicketType t : p.getRecords()) {
            rows.add(typeRow(t, null));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 前台在售票型：只下发 status=1，按 sort 倒序 */
    public List<Map<String, Object>> onSaleTypes() {
        List<TicketType> list = typeMapper.selectList(Wrappers.<TicketType>lambdaQuery()
                .eq(TicketType::getStatus, 1)
                .orderByDesc(TicketType::getSort).orderByAsc(TicketType::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TicketType t : list) {
            rows.add(typeRow(t, null));
        }
        return rows;
    }

    @Transactional
    public Long saveType(Map<String, Object> b) {
        TicketType t = new TicketType();
        applyType(t, b);
        if (t.getName() == null || t.getName().isBlank()) {
            throw new BizException(400, "票名不能为空");
        }
        if (t.getPrice() == null || t.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(400, "票价不能为空且不能为负");
        }
        t.setStatus(t.getStatus() == null ? 1 : t.getStatus());
        t.setSort(t.getSort() == null ? 0 : t.getSort());
        t.setDeleted(0);
        typeMapper.insert(t);
        return t.getId();
    }

    @Transactional
    public void updateType(Long id, Map<String, Object> b) {
        TicketType t = typeMapper.selectById(id);
        if (t == null) {
            throw new BizException(404, "票型不存在");
        }
        applyType(t, b);
        typeMapper.updateById(t);
    }

    @Transactional
    public void setTypeStatus(Long id, Integer status) {
        TicketType t = typeMapper.selectById(id);
        if (t == null) {
            throw new BizException(404, "票型不存在");
        }
        t.setStatus(status);
        typeMapper.updateById(t);
    }

    private void applyType(TicketType t, Map<String, Object> b) {
        if (b.containsKey("name")) t.setName(ParamUtil.str(b.get("name")));
        if (b.containsKey("period")) t.setPeriod(ParamUtil.intVal(b.get("period")));
        if (b.containsKey("price")) {
            String s = ParamUtil.str(b.get("price"));
            t.setPrice(s == null || s.isEmpty() ? null : new BigDecimal(s));
        }
        if (b.containsKey("startTime")) t.setStartTime(time(b.get("startTime")));
        if (b.containsKey("endTime")) t.setEndTime(time(b.get("endTime")));
        if (b.containsKey("coverImage")) t.setCoverImage(ParamUtil.str(b.get("coverImage")));
        if (b.containsKey("status")) t.setStatus(ParamUtil.intVal(b.get("status")));
        if (b.containsKey("sort")) t.setSort(ParamUtil.intVal(b.get("sort")));
    }

    /** "08:30" / "08:30:00" 都接受 */
    private java.time.LocalTime time(Object o) {
        String s = ParamUtil.str(o);
        if (s == null || s.isEmpty()) {
            return null;
        }
        if (s.length() == 5) {
            s = s + ":00";
        }
        return java.time.LocalTime.parse(s);
    }

    // ------------------------------------------------------------ 每日放票
    /** 某日各票型余量：前台购票页与运营放票页共用 */
    public List<Map<String, Object>> stockOfDate(LocalDate date) {
        LocalDate d = date == null ? LocalDate.now() : date;
        List<TicketType> types = typeMapper.selectList(Wrappers.<TicketType>lambdaQuery()
                .eq(TicketType::getStatus, 1)
                .orderByDesc(TicketType::getSort).orderByAsc(TicketType::getId));
        Map<Long, TicketStock> stocks = new HashMap<>();
        for (TicketStock s : stockMapper.selectList(Wrappers.<TicketStock>lambdaQuery()
                .eq(TicketStock::getVisitDate, d))) {
            stocks.put(s.getTicketTypeId(), s);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TicketType t : types) {
            TicketStock s = stocks.get(t.getId());
            Map<String, Object> m = typeRow(t, s);
            m.put("visitDate", d.toString());
            m.put("stockId", s == null ? null : s.getId());
            m.put("stock", s == null ? 0 : s.getStock());
            m.put("sold", s == null ? 0 : s.getSold());
            m.put("remain", s == null ? 0 : Math.max(0, s.getStock() - s.getSold()));
            m.put("expired", d.isBefore(LocalDate.now()));
            rows.add(m);
        }
        return rows;
    }

    public PageResult<Map<String, Object>> stockPage(int page, int size, LocalDate date, Long typeId) {
        LambdaQueryWrapper<TicketStock> w = Wrappers.lambdaQuery();
        if (date != null) {
            w.eq(TicketStock::getVisitDate, date);
        }
        if (typeId != null) {
            w.eq(TicketStock::getTicketTypeId, typeId);
        }
        w.orderByDesc(TicketStock::getVisitDate).orderByAsc(TicketStock::getTicketTypeId);
        Page<TicketStock> p = stockMapper.selectPage(new Page<>(page, size), w);
        Map<Long, TicketType> types = new HashMap<>();
        for (TicketType t : typeMapper.selectList(null)) {
            types.put(t.getId(), t);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TicketStock s : p.getRecords()) {
            TicketType t = types.get(s.getTicketTypeId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("visitDate", s.getVisitDate() == null ? null : s.getVisitDate().toString());
            m.put("ticketTypeId", s.getTicketTypeId());
            m.put("typeName", t == null ? "—" : t.getName());
            m.put("period", t == null ? null : Labels.ticketPeriod(t.getPeriod()));
            m.put("price", t == null ? "0.00" : t.getPrice().toPlainString());
            m.put("stock", s.getStock());
            m.put("sold", s.getSold());
            m.put("remain", Math.max(0, s.getStock() - s.getSold()));
            m.put("sellRate", s.getStock() == null || s.getStock() == 0 ? 0
                    : Math.round(s.getSold() * 1000.0 / s.getStock()) / 10.0);
            m.put("expired", s.getVisitDate() != null && s.getVisitDate().isBefore(LocalDate.now()));
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 批量放票：给日期区间内每一天、每个在售票型写入库存。
     * 已存在的 (票型, 日期) 跳过，不覆盖已售数据。
     */
    @Transactional
    public Map<String, Object> generateStock(LocalDate start, LocalDate end, Integer stock) {
        if (start == null || end == null) {
            throw new BizException(400, "请选择放票起止日期");
        }
        if (end.isBefore(start)) {
            throw new BizException(400, "结束日期不能早于开始日期");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BizException(400, "不能为已过去的日期放票");
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        if (days > 60) {
            throw new BizException(400, "单次最多放票 60 天");
        }
        int base = stock == null || stock <= 0 ? 200 : stock;
        List<TicketType> types = typeMapper.selectList(Wrappers.<TicketType>lambdaQuery()
                .eq(TicketType::getStatus, 1));
        if (types.isEmpty()) {
            throw new BizException(400, "没有在售票型，请先维护票型");
        }
        int created = 0;
        int skipped = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            for (TicketType t : types) {
                Long exists = stockMapper.selectCount(Wrappers.<TicketStock>lambdaQuery()
                        .eq(TicketStock::getTicketTypeId, t.getId())
                        .eq(TicketStock::getVisitDate, d));
                if (exists != null && exists > 0) {
                    skipped++;
                    continue;
                }
                TicketStock s = new TicketStock();
                s.setTicketTypeId(t.getId());
                s.setVisitDate(d);
                s.setStock(base);
                s.setSold(0);
                stockMapper.insert(s);
                created++;
            }
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("created", created);
        r.put("skipped", skipped);
        r.put("days", days);
        r.put("types", types.size());
        return r;
    }

    @Transactional
    public void updateStock(Long id, Integer stock) {
        TicketStock s = stockMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "库存记录不存在");
        }
        if (stock == null || stock <= 0) {
            throw new BizException(400, "放票量必须大于 0");
        }
        if (s.getSold() != null && stock < s.getSold()) {
            throw new BizException(400, "放票量不能小于已售数量 " + s.getSold());
        }
        s.setStock(stock);
        stockMapper.updateById(s);
    }

    private Map<String, Object> typeRow(TicketType t, TicketStock s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getName());
        m.put("period", t.getPeriod());
        m.put("periodText", Labels.ticketPeriod(t.getPeriod()));
        m.put("price", t.getPrice() == null ? "0.00" : t.getPrice().toPlainString());
        m.put("startTime", t.getStartTime() == null ? null : t.getStartTime().toString());
        m.put("endTime", t.getEndTime() == null ? null : t.getEndTime().toString());
        m.put("coverImage", t.getCoverImage());
        m.put("status", t.getStatus());
        m.put("sort", t.getSort());
        m.put("createTime", t.getCreateTime());
        return m;
    }
}
