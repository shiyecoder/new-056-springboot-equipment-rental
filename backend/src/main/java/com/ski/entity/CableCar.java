package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 缆车：实时等待时间与排队人数，运营侧调度依据 */
@Data
@TableName("cable_car")
public class CableCar {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Integer waitMinutes;

    private Integer queueCount;

    /** 1 运行 2 停运 3 检修 */
    private Integer status;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
