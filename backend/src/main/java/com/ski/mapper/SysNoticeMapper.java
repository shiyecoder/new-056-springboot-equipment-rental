package com.ski.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ski.entity.SysNotice;
import org.apache.ibatis.annotations.Mapper;

/** 站内公告与消息模板，支持按角色定向推送 */
@Mapper
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
}
