package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 操作日志：AOP 统一记录后台写操作 */
@Data
@TableName("sys_operation_log")
public class SysOperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 操作人 */
    private Long operatorId;

    /** 模块名 */
    private String module;

    /** 操作描述 */
    private String action;

    /** 请求地址 */
    private String requestUri;

    /** 请求方法 */
    private String requestMethod;

    /** 入参快照（脱敏） */
    private String params;

    /** 客户端 IP */
    private String ip;

    /** 耗时毫秒 */
    private Integer costMs;


    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
