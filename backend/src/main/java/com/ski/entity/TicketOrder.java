package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单：票 + 装备的组合。
 * 状态机 0 待付 → 1 已付 → 2 已取 → 3 已还；0/1 可取消到 4。
 * 押金状态 0 未冻结 → 1 已冻结 → 2 已退还 / 3 部分扣除。
 */
@Data
@TableName("ticket_order")
public class TicketOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    /** 雪友 sys_user.id */
    private Long customerId;

    /** 游玩日期，票按日限用，过期作废 */
    private LocalDate visitDate;

    private Long ticketTypeId;

    /** 票数 */
    private Integer quantity;

    private BigDecimal ticketAmount;

    private BigDecimal gearAmount;

    /** 押金总额 */
    private BigDecimal deposit;

    /** 损坏赔偿 */
    private BigDecimal damageFee;

    /** 已退押金 */
    private BigDecimal depositRefund;

    /** 0 未冻结 1 已冻结 2 已退还 3 部分扣除 */
    private Integer depositStatus;

    /** 0 待付 1 已付 2 已取 3 已还 4 已取消 */
    private Integer status;

    /** 到场取装备凭证 */
    private String pickupCode;

    private LocalDateTime payTime;
    private LocalDateTime pickupTime;
    private LocalDateTime returnTime;
    private LocalDateTime cancelTime;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
