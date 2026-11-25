package com.ski.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ski.common.BizException;
import com.ski.common.JwtUtil;
import com.ski.common.TokenStore;
import com.ski.common.UserContext;
import com.ski.entity.SysMenu;
import com.ski.entity.SysRole;
import com.ski.entity.SysRoleMenu;
import com.ski.entity.SysUser;
import com.ski.mapper.SysMenuMapper;
import com.ski.mapper.SysRoleMapper;
import com.ski.mapper.SysRoleMenuMapper;
import com.ski.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 认证与个人中心。
 * 登录返回 token + 用户信息 + 权限点 + 该角色可见菜单，前端据此渲染侧边栏。
 */
@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                       SysRoleMenuMapper roleMenuMapper, JwtUtil jwtUtil, TokenStore tokenStore) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.jwtUtil = jwtUtil;
        this.tokenStore = tokenStore;
    }

    /** 账号密码登录 */
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BizException(400, "账号与密码不能为空");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()).last("limit 1"));
        if (user == null || !encoder.matches(password, user.getPassword())) {
            throw new BizException(400, "账号或密码不正确");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "该账号已被禁用，请联系雪场运营");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        SysRole role = roleOf(user.getRoleCode());
        String token = jwtUtil.create(user.getId(), user.getUsername(), user.getRoleCode());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("userInfo", userInfo(user, role));
        data.put("permissions", permissions(role));
        data.put("menus", menusOf(user.getRoleCode()));
        return data;
    }

    /** 观众自助注册：固定 skier 角色，实名信息在下单时再校验 */
    public Map<String, Object> register(String username, String realName, String phone, String password) {
        if (username == null || username.trim().length() < 4) {
            throw new BizException(400, "账号至少 4 位");
        }
        if (password == null || password.length() < 6) {
            throw new BizException(400, "密码至少 6 位");
        }
        Long dup = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()));
        if (dup != null && dup > 0) {
            throw new BizException(400, "该账号已被注册");
        }
        SysUser u = new SysUser();
        u.setUsername(username.trim());
        u.setPassword(encoder.encode(password));
        u.setRealName(realName == null || realName.isBlank() ? username.trim() : realName.trim());
        u.setPhone(phone);
        u.setAvatar("/uploads/seed/avatar/0" + ((int) (Math.random() * 6) + 1) + ".jpg");
        u.setRoleCode("skier");
        u.setStatus(1);
        u.setDeleted(0);
        userMapper.insert(u);
        return login(u.getUsername(), password);
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            tokenStore.blacklist(token, jwtUtil.remainSeconds(token));
        }
    }

    public Map<String, Object> profile() {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(404, "账号不存在");
        }
        SysRole role = roleOf(user.getRoleCode());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userInfo", userInfo(user, role));
        data.put("permissions", permissions(role));
        data.put("menus", menusOf(user.getRoleCode()));
        return data;
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "新密码至少 6 位");
        }
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null || !encoder.matches(oldPassword == null ? "" : oldPassword, user.getPassword())) {
            throw new BizException(400, "当前密码不正确");
        }
        user.setPassword(encoder.encode(newPassword));
        userMapper.updateById(user);
    }

    public String updateAvatar(String avatar) {
        SysUser user = userMapper.selectById(UserContext.userId());
        user.setAvatar(avatar);
        userMapper.updateById(user);
        return avatar;
    }

    public void updateProfile(String realName, String phone) {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (realName != null) {
            user.setRealName(realName);
        }
        if (phone != null) {
            user.setPhone(phone);
        }
        userMapper.updateById(user);
    }

    private SysRole roleOf(String code) {
        return roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, code).last("limit 1"));
    }

    private List<String> permissions(SysRole role) {
        if (role == null || role.getPermissions() == null || role.getPermissions().isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(role.getPermissions().replaceAll("[\\[\\]\"]", "").split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    private Map<String, Object> userInfo(SysUser user, SysRole role) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("phone", user.getPhone());
        info.put("avatar", user.getAvatar());
        info.put("roleCode", user.getRoleCode());
        info.put("roleName", role == null ? user.getRoleCode() : role.getName());
        info.put("lastLoginAt", user.getLastLoginAt());
        return info;
    }

    /** 按角色取菜单（sys_role_menu → sys_menu），按 sort 升序 */
    public List<Map<String, Object>> menusOf(String roleCode) {
        SysRole role = roleOf(roleCode);
        List<SysMenu> menus;
        if (role == null) {
            menus = Collections.emptyList();
        } else {
            List<Long> ids = roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                            .eq(SysRoleMenu::getRoleId, role.getId()))
                    .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());
            if (ids.isEmpty()) {
                menus = Collections.emptyList();
            } else {
                menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                        .in(SysMenu::getId, ids).eq(SysMenu::getVisible, 1)
                        .orderByAsc(SysMenu::getSort));
            }
        }
        return buildTree(menus);
    }

    /** 平铺菜单转两级树，前端侧边栏直接消费 */
    public List<Map<String, Object>> buildTree(List<SysMenu> menus) {
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", m.getId());
            node.put("name", m.getName());
            node.put("path", m.getPath());
            node.put("icon", m.getIcon());
            node.put("sort", m.getSort());
            node.put("menuType", m.getMenuType());
            node.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), node);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : menus) {
            Map<String, Object> node = nodes.get(m.getId());
            Long pid = m.getParentId() == null ? 0L : m.getParentId();
            Map<String, Object> parent = nodes.get(pid);
            if (pid != 0L && parent != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> kids = (List<Map<String, Object>>) parent.get("children");
                kids.add(node);
            } else {
                roots.add(node);
            }
        }
        return roots;
    }
}
