package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysDict;
import org.apache.ibatis.annotations.Mapper;

/** 数据字典：状态、类型等枚举的展示文案 */
@Mapper
public interface SysDictMapper extends BaseMapper<SysDict> {
}
