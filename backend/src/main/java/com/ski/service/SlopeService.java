package com.ski.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ski.common.*;
import com.ski.entity.CableCar;
import com.ski.entity.Slope;
import com.ski.entity.TicketOrder;
import com.ski.mapper.CableCarMapper;
import com.ski.mapper.SlopeMapper;
import com.ski.mapper.TicketOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 雪场运营：雪道状态与拥挤度、缆车排队。
 *
 * 拥挤度两层口径：
 * - 库里的 crowd_level 是运营手工校准值（压雪、临时封闭等人工判断）
 * - 接口下发的 inPark 与 estimateCrowd 是按当日客流估算的参考值，用于引导分流
 */
@Service
public class SlopeService {

    private final SlopeMapper slopeMapper;
    private final CableCarMapper cableMapper;
    private final TicketOrderMapper orderMapper;

    public SlopeService(SlopeMapper slopeMapper, CableCarMapper cableMapper, TicketOrderMapper orderMapper) {
        this.slopeMapper = slopeMapper;
        this.cableMapper = cableMapper;
        this.orderMapper = orderMapper;
    }

    /** 今日在园人数（近似）：当日已支付/已取/已还订单的票数 */
    public int inPark(LocalDate date) {
        List<TicketOrder> list = orderMapper.selectList(Wrappers.<TicketOrder>lambdaQuery()
                .eq(TicketOrder::getVisitDate, date)
                .in(TicketOrder::getStatus, 1, 2, 3));
        int n = 0;
        for (TicketOrder o : list) {
            n += o.getQuantity() == null ? 0 : o.getQuantity();
        }
        return n;
    }

    public List<Map<String, Object>> slopeList() {
        List<Slope> list = slopeMapper.selectList(Wrappers.<Slope>lambdaQuery()
                .orderByAsc(Slope::getLevel).orderByAsc(Slope::getId));
        int inPark = inPark(LocalDate.now());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Slope s : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("level", s.getLevel());
            m.put("levelText", Labels.slopeLevel(s.getLevel()));
            m.put("lengthM", s.getLengthM());
            m.put("status", s.getStatus());
            m.put("statusText", Labels.slopeStatus(s.getStatus()));
            m.put("crowdLevel", s.getCrowdLevel());
            m.put("crowdText", Labels.crowd(s.getCrowdLevel()));
            m.put("capacity", s.getCapacity());
            m.put("image", s.getImage());
            m.put("remark", s.getRemark());
            // 参考值：把当日客流按承载能力分摊到各条开放雪道
            int openCapacity = 0;
            for (Slope x : list) {
                if (x.getStatus() != null && x.getStatus() == 1) {
                    openCapacity += x.getCapacity() == null ? 0 : x.getCapacity();
                }
            }
            int est = 0;
            if (openCapacity > 0 && s.getStatus() != null && s.getStatus() == 1 && s.getCapacity() != null) {
                est = (int) Math.round(inPark * 1.0 * s.getCapacity() / openCapacity);
            }
            m.put("estimatePeople", est);
            m.put("loadRate", s.getCapacity() == null || s.getCapacity() == 0 ? 0
                    : Math.min(100, Math.round(est * 1000.0 / s.getCapacity()) / 10.0));
            rows.add(m);
        }
        return rows;
    }

    @Transactional
    public void updateSlope(Long id, Map<String, Object> b) {
        Slope s = slopeMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "雪道不存在");
        }
        if (b.containsKey("status")) {
            Integer st = ParamUtil.intVal(b.get("status"));
            if (st == null || st < 1 || st > 3) {
                throw new BizException(400, "雪道状态只能是开放/关闭/压雪中");
            }
            s.setStatus(st);
            // 关闭的雪道不参与分流，拥挤度归为畅通
            if (st == 2) s.setCrowdLevel(1);
        }
        if (b.containsKey("crowdLevel")) {
            Integer c = ParamUtil.intVal(b.get("crowdLevel"));
            if (c == null || c < 1 || c > 4) {
                throw new BizException(400, "拥挤度只能是畅通/适中/拥挤/爆满");
            }
            s.setCrowdLevel(c);
        }
        if (b.containsKey("capacity")) s.setCapacity(ParamUtil.intVal(b.get("capacity")));
        if (b.containsKey("remark")) s.setRemark(ParamUtil.str(b.get("remark")));
        slopeMapper.updateById(s);
    }

    /**
     * 按当前在园人数重算拥挤度：负载率 <30% 畅通、<60% 适中、<85% 拥挤，其余爆满。
     * 关闭与压雪中的雪道不参与重算。
     */
    @Transactional
    public Map<String, Object> refreshCrowd() {
        int inPark = inPark(LocalDate.now());
        List<Slope> list = slopeMapper.selectList(Wrappers.<Slope>lambdaQuery());
        int openCapacity = 0;
        for (Slope s : list) {
            if (s.getStatus() != null && s.getStatus() == 1) {
                openCapacity += s.getCapacity() == null ? 0 : s.getCapacity();
            }
        }
        int changed = 0;
        for (Slope s : list) {
            if (s.getStatus() == null || s.getStatus() != 1 || s.getCapacity() == null || s.getCapacity() == 0) {
                continue;
            }
            double load = openCapacity == 0 ? 0 : 1.0 * s.getCapacity() / openCapacity * inPark / s.getCapacity();
            int crowd = load < 0.3 ? 1 : load < 0.6 ? 2 : load < 0.85 ? 3 : 4;
            if (!Objects.equals(crowd, s.getCrowdLevel())) {
                s.setCrowdLevel(crowd);
                slopeMapper.updateById(s);
                changed++;
            }
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("inPark", inPark);
        r.put("changed", changed);
        r.put("message", "按在园 " + inPark + " 人重算，更新 " + changed + " 条雪道拥挤度");
        return r;
    }

    // ------------------------------------------------------------ 缆车
    public List<Map<String, Object>> cableList() {
        List<CableCar> list = cableMapper.selectList(Wrappers.<CableCar>lambdaQuery().orderByAsc(CableCar::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CableCar c : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("waitMinutes", c.getWaitMinutes());
            m.put("queueCount", c.getQueueCount());
            m.put("status", c.getStatus());
            m.put("statusText", Labels.cableStatus(c.getStatus()));
            m.put("remark", c.getRemark());
            rows.add(m);
        }
        return rows;
    }

    @Transactional
    public void updateCable(Long id, Map<String, Object> b) {
        CableCar c = cableMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "缆车不存在");
        }
        if (b.containsKey("waitMinutes")) {
            Integer w = ParamUtil.intVal(b.get("waitMinutes"));
            if (w == null || w < 0 || w > 180) {
                throw new BizException(400, "等待时间需在 0-180 分钟之间");
            }
            c.setWaitMinutes(w);
        }
        if (b.containsKey("queueCount")) c.setQueueCount(ParamUtil.intVal(b.get("queueCount")));
        if (b.containsKey("status")) {
            Integer st = ParamUtil.intVal(b.get("status"));
            if (st == null || st < 1 || st > 3) {
                throw new BizException(400, "缆车状态只能是运行/停运/检修");
            }
            c.setStatus(st);
        }
        if (b.containsKey("remark")) c.setRemark(ParamUtil.str(b.get("remark")));
        cableMapper.updateById(c);
    }
}
