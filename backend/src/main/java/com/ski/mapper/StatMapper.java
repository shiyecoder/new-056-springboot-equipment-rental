package com.ski.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计看板专用的聚合查询。
 * 复杂 SQL 集中在这里，Service 只做数据整形。
 */
@Mapper
public interface StatMapper {

    /** 近 N 天每日票款（金额 + 票数），用于营收趋势 */
    @Select("SELECT DATE_FORMAT(visit_date,'%m-%d') AS d, SUM(ticket_amount) AS amt, SUM(quantity) AS qty "
            + "FROM ticket_order WHERE deleted = 0 AND status IN (1,2,3) "
            + "AND visit_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) "
            + "GROUP BY visit_date ORDER BY visit_date")
    List<Map<String, Object>> dailyAmount(int days);

    /** 票型销量分布 */
    @Select("SELECT t.name AS name, IFNULL(SUM(o.quantity),0) AS qty "
            + "FROM ticket_type t LEFT JOIN ticket_order o ON o.ticket_type_id = t.id AND o.deleted = 0 "
            + "AND o.status IN (1,2,3) GROUP BY t.id ORDER BY t.sort")
    List<Map<String, Object>> typeSales();

    /** 装备品类出租件数 */
    @Select("SELECT g.category AS category, IFNULL(SUM(r.quantity),0) AS qty "
            + "FROM gear_rental r JOIN gear g ON g.id = r.gear_id GROUP BY g.category ORDER BY g.category")
    List<Map<String, Object>> gearCategory();

    /** 押金状态分布 */
    @Select("SELECT deposit_status AS st, COUNT(*) AS cnt, IFNULL(SUM(deposit),0) AS amt "
            + "FROM ticket_order WHERE deleted = 0 GROUP BY deposit_status")
    List<Map<String, Object>> depositStat();

    /** 近 7 天每日订单笔数（按订单创建时间） */
    @Select("SELECT DATE_FORMAT(create_time,'%m-%d') AS d, COUNT(*) AS cnt FROM ticket_order "
            + "WHERE deleted = 0 AND create_time >= DATE_SUB(CURDATE(), INTERVAL 7 DAY) "
            + "GROUP BY DATE_FORMAT(create_time,'%m-%d') ORDER BY MIN(create_time)")
    List<Map<String, Object>> weekOrders();
}
