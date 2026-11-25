package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 每日库存：按日放票，售完即止；type + date 唯一 */
@Data
@TableName("ticket_stock")
public class TicketStock {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ticketTypeId;

    private LocalDate visitDate;

    /** 当日放票量 */
    private Integer stock;

    /** 已售数量 */
    private Integer sold;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
