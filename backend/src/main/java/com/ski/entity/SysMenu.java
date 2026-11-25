package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 菜单表：按角色动态下发，驱动前端侧边栏 */
@Data
@TableName("sys_menu")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 上级菜单，0 为顶级 */
    private Long parentId;

    /** 菜单名称 */
    private String name;

    /** 路由地址 */
    private String path;

    /** 图标标识 */
    private String icon;

    /** 排序号 */
    private Integer sort;

    /** 1 目录 2 菜单 */
    private Integer menuType;

    /** 1 显示 0 隐藏 */
    private Integer visible;


    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
