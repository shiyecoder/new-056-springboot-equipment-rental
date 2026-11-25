package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

/** 角色表：角色与权限点绑定，前端按权限点控制菜单与按钮显隐 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
}
