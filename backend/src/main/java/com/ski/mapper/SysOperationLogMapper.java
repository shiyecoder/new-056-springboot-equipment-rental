package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/** 操作日志：AOP 统一记录后台写操作 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
