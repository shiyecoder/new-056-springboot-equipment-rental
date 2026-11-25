package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;

/** 菜单表：按角色动态下发，驱动前端侧边栏 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {
}
