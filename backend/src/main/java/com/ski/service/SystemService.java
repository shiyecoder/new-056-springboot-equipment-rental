package com.ski.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ski.common.BizException;
import com.ski.common.PageResult;
import com.ski.common.ParamUtil;
import com.ski.entity.*;
import com.ski.mapper.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 系统管理：用户、角色、菜单、字典、操作日志。
 * 角色分配菜单直接改 sys_role_menu，前端下次登录按角色重新拉菜单。
 */
@Service
public class SystemService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysDictMapper dictMapper;
    private final SysOperationLogMapper logMapper;
    private final AuthService authService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /** 字典类型 → 中文名，前端字典页直接展示 */
    private static final Map<String, String> DICT_NAMES = new LinkedHashMap<>();

    static {
        DICT_NAMES.put("gear_category", "装备品类");
        DICT_NAMES.put("ticket_period", "雪票时段");
        DICT_NAMES.put("slope_level", "雪道难度");
        DICT_NAMES.put("order_status", "订单状态");
        DICT_NAMES.put("deposit_status", "押金状态");
        DICT_NAMES.put("slope_status", "雪道状态");
    }

    public SystemService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                         SysRoleMenuMapper roleMenuMapper, SysDictMapper dictMapper,
                         SysOperationLogMapper logMapper, AuthService authService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.dictMapper = dictMapper;
        this.logMapper = logMapper;
        this.authService = authService;
    }

    // ---------------------------------------------------------------- 用户
    public PageResult<Map<String, Object>> userPage(int page, int size, String keyword, String roleCode,
                                                    Integer status) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser> w = Wrappers.lambdaQuery();
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            w.and(x -> x.like(SysUser::getUsername, k).or().like(SysUser::getRealName, k));
        }
        if (roleCode != null && !roleCode.isBlank()) {
            w.eq(SysUser::getRoleCode, roleCode);
        }
        if (status != null) {
            w.eq(SysUser::getStatus, status);
        }
        w.orderByAsc(SysUser::getId);
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), w);
        Map<String, SysRole> roles = new HashMap<>();
        for (SysRole r : roleMapper.selectList(null)) {
            roles.put(r.getCode(), r);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("realName", u.getRealName());
            m.put("phone", u.getPhone());
            m.put("avatar", u.getAvatar());
            m.put("roleCode", u.getRoleCode());
            m.put("roleName", roles.containsKey(u.getRoleCode()) ? roles.get(u.getRoleCode()).getName() : u.getRoleCode());
            m.put("status", u.getStatus());
            m.put("lastLoginAt", u.getLastLoginAt());
            m.put("createTime", u.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional
    public Long saveUser(Map<String, Object> b) {
        String username = ParamUtil.str(b.get("username"));
        String password = ParamUtil.str(b.get("password"));
        if (username == null || username.isBlank()) {
            throw new BizException(400, "账号不能为空");
        }
        Long dup = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (dup != null && dup > 0) {
            throw new BizException(400, "账号已存在");
        }
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(encoder.encode(password == null || password.isBlank() ? "123456" : password));
        u.setRealName(ParamUtil.str(b.get("realName")));
        u.setPhone(ParamUtil.str(b.get("phone")));
        u.setAvatar(ParamUtil.str(b.get("avatar")));
        u.setRoleCode(ParamUtil.str(b.get("roleCode")) == null ? "skier" : ParamUtil.str(b.get("roleCode")));
        u.setStatus(1);
        u.setDeleted(0);
        userMapper.insert(u);
        return u.getId();
    }

    @Transactional
    public void updateUser(Long id, Map<String, Object> b) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        if (b.containsKey("realName")) {
            u.setRealName(ParamUtil.str(b.get("realName")));
        }
        if (b.containsKey("phone")) {
            u.setPhone(ParamUtil.str(b.get("phone")));
        }
        if (b.containsKey("roleCode")) {
            u.setRoleCode(ParamUtil.str(b.get("roleCode")));
        }
        if (b.containsKey("avatar")) {
            u.setAvatar(ParamUtil.str(b.get("avatar")));
        }
        userMapper.updateById(u);
    }

    @Transactional
    public void setUserStatus(Long id, Integer status) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        if ("admin".equals(u.getUsername()) && status != null && status == 0) {
            throw new BizException(400, "默认管理员不能被禁用");
        }
        u.setStatus(status);
        userMapper.updateById(u);
    }

    @Transactional
    public void resetPassword(Long id, String password) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        u.setPassword(encoder.encode(password == null || password.isBlank() ? "123456" : password));
        userMapper.updateById(u);
    }

    // ---------------------------------------------------------------- 角色
    public List<Map<String, Object>> roleList() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysRole r : roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId))) {
            Long users = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getRoleCode, r.getCode()));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("permissions", r.getPermissions() == null ? ""
                    : r.getPermissions().replaceAll("[\\[\\]\"]", "").replace(",", "、"));
            m.put("remark", r.getRemark());
            m.put("userCount", users == null ? 0 : users);
            m.put("menuIds", roleMenuIds(r.getId()));
            rows.add(m);
        }
        return rows;
    }

    public List<Long> roleMenuIds(Long roleId) {
        List<Long> ids = new ArrayList<>();
        for (SysRoleMenu rm : roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                .eq(SysRoleMenu::getRoleId, roleId))) {
            ids.add(rm.getMenuId());
        }
        return ids;
    }

    @Transactional
    public void saveRole(Map<String, Object> b) {
        String code = ParamUtil.str(b.get("code"));
        String name = ParamUtil.str(b.get("name"));
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new BizException(400, "角色编码与名称不能为空");
        }
        Long dup = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, code));
        if (dup != null && dup > 0) {
            throw new BizException(400, "角色编码已存在");
        }
        SysRole r = new SysRole();
        r.setCode(code);
        r.setName(name);
        r.setPermissions(ParamUtil.str(b.get("permissions")));
        r.setRemark(ParamUtil.str(b.get("remark")));
        roleMapper.insert(r);
    }

    @Transactional
    public void updateRole(Long id, Map<String, Object> b) {
        SysRole r = roleMapper.selectById(id);
        if (r == null) {
            throw new BizException(404, "角色不存在");
        }
        if (b.containsKey("name")) {
            r.setName(ParamUtil.str(b.get("name")));
        }
        if (b.containsKey("permissions")) {
            r.setPermissions(ParamUtil.str(b.get("permissions")));
        }
        if (b.containsKey("remark")) {
            r.setRemark(ParamUtil.str(b.get("remark")));
        }
        roleMapper.updateById(r);
    }

    /** 为角色分配菜单：先删后插 */
    @Transactional
    public void assignMenus(Long roleId, List<Long> menuIds) {
        SysRole r = roleMapper.selectById(roleId);
        if (r == null) {
            throw new BizException(404, "角色不存在");
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds != null) {
            for (Long mid : menuIds) {
                SysRoleMenu rm = new SysRoleMenu();
                rm.setRoleId(roleId);
                rm.setMenuId(mid);
                roleMenuMapper.insert(rm);
            }
        }
    }

    // ---------------------------------------------------------------- 菜单
    public List<Map<String, Object>> menuList() {
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort));
        Map<Long, String> names = new HashMap<>();
        for (SysMenu m : menus) {
            names.put(m.getId(), m.getName());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysMenu m : menus) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("parentId", m.getParentId());
            row.put("parentName", m.getParentId() == null || m.getParentId() == 0
                    ? "—" : names.getOrDefault(m.getParentId(), "—"));
            row.put("name", m.getName());
            row.put("path", m.getPath());
            row.put("icon", m.getIcon());
            row.put("sort", m.getSort());
            row.put("menuType", m.getMenuType());
            row.put("visible", m.getVisible());
            rows.add(row);
        }
        return rows;
    }

    /** 菜单树（分配菜单弹窗用） */
    public List<Map<String, Object>> menuTree() {
        return authService.buildTree(menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort)));
    }

    // ---------------------------------------------------------------- 字典
    /** 字典按 type 分组下发：{ dictType, dictName, count, items:[{label,value,sort}] } */
    public List<Map<String, Object>> dictList(String type) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysDict> w = Wrappers.lambdaQuery();
        if (type != null && !type.isBlank()) {
            w.eq(SysDict::getType, type);
        }
        w.orderByAsc(SysDict::getType).orderByAsc(SysDict::getSort);
        List<SysDict> list = dictMapper.selectList(w);
        Map<String, List<SysDict>> grouped = new LinkedHashMap<>();
        for (SysDict d : list) {
            grouped.computeIfAbsent(d.getType(), k -> new ArrayList<>()).add(d);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<SysDict>> e : grouped.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("dictType", e.getKey());
            m.put("dictName", DICT_NAMES.getOrDefault(e.getKey(), e.getKey()));
            m.put("count", e.getValue().size());
            List<Map<String, Object>> items = new ArrayList<>();
            StringBuilder labels = new StringBuilder();
            for (SysDict d : e.getValue()) {
                Map<String, Object> it = new LinkedHashMap<>();
                it.put("label", d.getLabel());
                it.put("value", d.getValue());
                it.put("sort", d.getSort());
                items.add(it);
                labels.append(d.getLabel()).append(" / ");
            }
            m.put("items", items);
            m.put("labels", labels.length() > 3
                    ? labels.substring(0, labels.length() - 3) : "");
            m.put("status", 1);
            rows.add(m);
        }
        return rows;
    }

    // ---------------------------------------------------------------- 日志
    public PageResult<Map<String, Object>> logPage(int page, int size, String module, String keyword) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysOperationLog> w = Wrappers.lambdaQuery();
        if (module != null && !module.isBlank()) {
            w.eq(SysOperationLog::getModule, module);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.like(SysOperationLog::getAction, keyword.trim());
        }
        w.orderByDesc(SysOperationLog::getId);
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size), w);
        Map<Long, String> users = new HashMap<>();
        for (SysUser u : userMapper.selectList(null)) {
            users.put(u.getId(), u.getRealName());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysOperationLog l : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("operatorName", l.getOperatorId() == null ? "系统"
                    : users.getOrDefault(l.getOperatorId(), "—"));
            m.put("module", l.getModule());
            m.put("action", l.getAction());
            m.put("requestUri", l.getRequestUri());
            m.put("requestMethod", l.getRequestMethod());
            m.put("ip", l.getIp());
            m.put("costMs", l.getCostMs());
            m.put("createTime", l.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

}
