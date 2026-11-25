package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 装备：按尺码管理库存，押金与日租金分开计价 */
@Data
@TableName("gear")
public class Gear {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 装备编号，取件扫码用 */
    private String skuNo;

    private String name;

    /** 1 雪板 2 雪鞋 3 雪服 4 头盔 */
    private Integer category;

    /** 尺码，按身高体重推荐 */
    private String size;

    /** 押金 */
    private BigDecimal deposit;

    /** 日租金 */
    private BigDecimal rentPrice;

    /** 可租库存 */
    private Integer stock;

    private String image;

    /** 1 可租 0 停用 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
