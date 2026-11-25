package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysFile;
import org.apache.ibatis.annotations.Mapper;

/** 统一上传记录：业务表只存 URL，便于清理与防盗链 */
@Mapper
public interface SysFileMapper extends BaseMapper<SysFile> {
}
