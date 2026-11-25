package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** 雪票类型：全天 / 半天 / 夜场，按时段定价（需求文档 4.4） */
@Data
@TableName("ticket_type")
public class TicketType {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 票名 */
    private String name;

    /** 1 全天 2 半天 3 夜场 */
    private Integer period;

    /** 挂牌价 */
    private BigDecimal price;

    /** 生效时间 */
    private LocalTime startTime;

    /** 失效时间 */
    private LocalTime endTime;

    /** 票型配图（本地 uploads/seed/ticket） */
    private String coverImage;

    /** 1 在售 0 停售 */
    private Integer status;

    private Integer sort;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
