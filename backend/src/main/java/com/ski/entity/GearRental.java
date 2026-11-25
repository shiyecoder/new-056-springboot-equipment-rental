package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 装备租用明细：逐件记录，归还时按件定责 */
@Data
@TableName("gear_rental")
public class GearRental {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long gearId;

    /** 逐件编号（扫码核对，形如 SKI-BD-0213） */
    private String gearCode;

    private Integer quantity;

    /** 0 未归还 1 已归还 */
    private Integer returned;

    /** 该件损坏赔偿 */
    private BigDecimal damageFee;

    private String damageNote;

    private String damagePhoto;

    private LocalDateTime returnTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
