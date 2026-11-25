package com.ski.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ski.common.BizException;
import com.ski.common.PageResult;
import com.ski.common.ParamUtil;
import com.ski.common.UserContext;
import com.ski.entity.SysDict;
import com.ski.entity.SysNotice;
import com.ski.mapper.SysDictMapper;
import com.ski.mapper.SysNoticeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** 公告与字典：公告按角色定向推送，字典给前端状态文案兜底。 */
@Service
public class CommonService {

    private final SysNoticeMapper noticeMapper;
    private final SysDictMapper dictMapper;

    public CommonService(SysNoticeMapper noticeMapper, SysDictMapper dictMapper) {
        this.noticeMapper = noticeMapper;
        this.dictMapper = dictMapper;
    }

    public PageResult<Map<String, Object>> noticePage(int page, int size, String keyword,
                                                      String targetRole, Integer status) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysNotice> w = Wrappers.lambdaQuery();
        if (keyword != null && !keyword.isBlank()) {
            w.like(SysNotice::getTitle, keyword.trim());
        }
        if (targetRole != null && !targetRole.isBlank()) {
            w.eq(SysNotice::getTargetRole, targetRole);
        }
        if (status != null) {
            w.eq(SysNotice::getPublishStatus, status);
        }
        w.orderByDesc(SysNotice::getId);
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("content", n.getContent());
            m.put("targetRole", n.getTargetRole() == null ? "全部" : n.getTargetRole());
            m.put("publishStatus", n.getPublishStatus());
            m.put("publishStatusText", n.getPublishStatus() == null ? "—"
                    : (n.getPublishStatus() == 0 ? "草稿" : (n.getPublishStatus() == 1 ? "已发布" : "已下线")));
            m.put("publishAt", n.getPublishAt());
            m.put("createTime", n.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional
    public Long saveNotice(Map<String, Object> b) {
        String title = ParamUtil.str(b.get("title"));
        if (title == null || title.isBlank()) {
            throw new BizException(400, "公告标题不能为空");
        }
        SysNotice n = new SysNotice();
        n.setTitle(title);
        n.setContent(ParamUtil.str(b.get("content")));
        n.setTargetRole(ParamUtil.str(b.get("targetRole")));
        n.setPublishStatus(ParamUtil.intVal(b.get("publishStatus"), 1));
        n.setPublishAt(n.getPublishStatus() == 1 ? LocalDateTime.now() : null);
        n.setCreateBy(UserContext.getOrNull() == null ? null : UserContext.userId());
        noticeMapper.insert(n);
        return n.getId();
    }

    @Transactional
    public void updateNotice(Long id, Map<String, Object> b) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        if (b.containsKey("title")) {
            n.setTitle(ParamUtil.str(b.get("title")));
        }
        if (b.containsKey("content")) {
            n.setContent(ParamUtil.str(b.get("content")));
        }
        if (b.containsKey("targetRole")) {
            n.setTargetRole(ParamUtil.str(b.get("targetRole")));
        }
        if (b.get("publishStatus") != null) {
            int st = ParamUtil.intVal(b.get("publishStatus"), 1);
            n.setPublishStatus(st);
            if (st == 1) {
                n.setPublishAt(LocalDateTime.now());
            }
        }
        noticeMapper.updateById(n);
    }

    @Transactional
    public void deleteNotice(Long id) {
        noticeMapper.deleteById(id);
    }

    /** 前台可见公告：已发布且面向观众或全体 */
    public List<Map<String, Object>> publicNotices(int limit) {
        List<SysNotice> list = noticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1)
                .and(x -> x.isNull(SysNotice::getTargetRole).or()
                        .eq(SysNotice::getTargetRole, "").or().eq(SysNotice::getTargetRole, "viewer"))
                .orderByDesc(SysNotice::getPublishAt)
                .last("limit " + Math.max(1, limit)));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("content", n.getContent());
            m.put("publishAt", n.getPublishAt());
            rows.add(m);
        }
        return rows;
    }

    public List<Map<String, Object>> dict(String type) {
        List<SysDict> list = dictMapper.selectList(Wrappers.<SysDict>lambdaQuery()
                .eq(SysDict::getType, type).orderByAsc(SysDict::getSort));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysDict d : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", d.getLabel());
            m.put("value", d.getValue());
            rows.add(m);
        }
        return rows;
    }
}
