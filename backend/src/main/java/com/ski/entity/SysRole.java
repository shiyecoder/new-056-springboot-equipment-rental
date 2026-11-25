package com.ski.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色表：角色与权限点绑定，前端按权限点控制菜单与按钮显隐 */
@Data
@TableName("sys_role")
public class SysRole {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 角色编码 */
    private String code;

    /** 角色名称 */
    private String name;

    /** 权限点 JSON 数组 */
    private String permissions;

    /** 备注 */
    private String remark;


    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
