package com.ski.common;

/**
 * 状态码 → 中文文案。需求文档 4.1 明确「状态字段统一 tinyint，不用英文枚举入库」，
 * 因此所有展示文案集中在这里，前后端文案口径一致。
 */
public final class Labels {

    private Labels() {
    }

    /** 订单状态：0 待付 1 已付 2 已取 3 已还 4 已取消 */
    public static String orderStatus(Integer s) {
        if (s == null) return "—";
        switch (s) {
            case 0: return "待支付";
            case 1: return "已支付";
            case 2: return "已取装备";
            case 3: return "已归还";
            case 4: return "已取消";
            default: return "未知";
        }
    }

    /** 押金状态：0 未冻结 1 已冻结 2 已退还 3 部分扣除 */
    public static String depositStatus(Integer s) {
        if (s == null) return "—";
        switch (s) {
            case 0: return "未冻结";
            case 1: return "已冻结";
            case 2: return "已退还";
            case 3: return "部分扣除";
            default: return "未知";
        }
    }

    /** 装备品类：1 雪板 2 雪鞋 3 雪服 4 头盔 */
    public static String gearCategory(Integer c) {
        if (c == null) return "—";
        switch (c) {
            case 1: return "雪板";
            case 2: return "雪鞋";
            case 3: return "雪服";
            case 4: return "头盔";
            default: return "其他";
        }
    }

    /** 票型时段：1 全天 2 半天 3 夜场 */
    public static String ticketPeriod(Integer p) {
        if (p == null) return "—";
        switch (p) {
            case 1: return "全天";
            case 2: return "半天";
            case 3: return "夜场";
            default: return "其他";
        }
    }

    /** 雪道难度：1 初级 2 中级 3 高级 4 野雪 */
    public static String slopeLevel(Integer l) {
        if (l == null) return "—";
        switch (l) {
            case 1: return "初级";
            case 2: return "中级";
            case 3: return "高级";
            case 4: return "野雪";
            default: return "其他";
        }
    }

    /** 雪道状态：1 开放 2 关闭 3 压雪中 */
    public static String slopeStatus(Integer s) {
        if (s == null) return "—";
        switch (s) {
            case 1: return "开放";
            case 2: return "关闭";
            case 3: return "压雪中";
            default: return "未知";
        }
    }

    /** 拥挤度：1 畅通 2 适中 3 拥挤 4 爆满 */
    public static String crowd(Integer c) {
        if (c == null) return "—";
        switch (c) {
            case 1: return "畅通";
            case 2: return "适中";
            case 3: return "拥挤";
            case 4: return "爆满";
            default: return "未知";
        }
    }

    /** 缆车状态：1 运行 2 停运 3 检修 */
    public static String cableStatus(Integer s) {
        if (s == null) return "—";
        switch (s) {
            case 1: return "运行";
            case 2: return "停运";
            case 3: return "检修";
            default: return "未知";
        }
    }

    /** 维护单类型：1 报修 2 报废 */
    public static String maintType(Integer t) {
        if (t == null) return "—";
        return t == 1 ? "报修" : "报废";
    }

    /** 维护单状态：0 待处理 1 维修中 2 已完成 3 已报废 */
    public static String maintStatus(Integer s) {
        if (s == null) return "—";
        switch (s) {
            case 0: return "待处理";
            case 1: return "维修中";
            case 2: return "已完成";
            case 3: return "已报废";
            default: return "未知";
        }
    }
}
