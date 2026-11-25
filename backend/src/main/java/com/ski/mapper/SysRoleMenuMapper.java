package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;

/** 角色-菜单关联表 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
}
