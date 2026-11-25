package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.Gear;
import org.apache.ibatis.annotations.Mapper;

/** Gear 数据访问 */
@Mapper
public interface GearMapper extends BaseMapper<Gear> {
}
