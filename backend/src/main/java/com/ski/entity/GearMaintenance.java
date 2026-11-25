package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 装备维护：报修 / 报废，完成后回写装备库存 */
@Data
@TableName("gear_maintenance")
public class GearMaintenance {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long gearId;

    /** 1 报修 2 报废 */
    private Integer type;

    private Integer quantity;

    private String reason;

    /** 0 待处理 1 维修中 2 已完成 3 已报废 */
    private Integer status;

    private String photo;

    private Long reportBy;

    private Long handleBy;

    private LocalDateTime reportTime;

    private LocalDateTime finishTime;

    private BigDecimal cost;
}
