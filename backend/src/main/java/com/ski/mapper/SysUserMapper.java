package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/** 用户表：统一账号表，通过 role_code 区分角色 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
