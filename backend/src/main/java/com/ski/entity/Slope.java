package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 雪道：开放 / 关闭 / 压雪中，拥挤度实时展示用于分流 */
@Data
@TableName("slope")
public class Slope {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /** 1 初级 2 中级 3 高级 4 野雪 */
    private Integer level;

    private Integer lengthM;

    /** 1 开放 2 关闭 3 压雪中 */
    private Integer status;

    /** 1 畅通 2 适中 3 拥挤 4 爆满 */
    private Integer crowdLevel;

    /** 瞬时承载人数 */
    private Integer capacity;

    private String image;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
