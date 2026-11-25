package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/** 数据字典：状态、类型等枚举的展示文案（type + value 唯一语义） */
@Data
@TableName("sys_dict")
public class SysDict {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 字典类型，如 order_status */
    private String type;

    /** 展示文案，如 已支付 */
    private String label;

    /** 入库值，如 1 */
    private String value;

    private Integer sort;

    private String remark;
}
