package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 站内公告与消息模板，支持按角色定向推送 */
@Data
@TableName("sys_notice")
public class SysNotice {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 标题 */
    private String title;

    /** 正文 */
    private String content;

    /** 目标角色，空表示全体 */
    private String targetRole;

    /** 0 草稿 1 已发布 2 已下线 */
    private Integer publishStatus;

    /** 发布时间 */
    private LocalDateTime publishAt;

    /** 创建人 */
    private Long createBy;


    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
