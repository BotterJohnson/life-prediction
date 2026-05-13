package com.botter.auth.config;

import cn.dev33.satoken.stp.StpInterface;
import com.botter.auth.context.UserContextHolder;
import com.botter.auth.service.IAuthPermissionService;
import com.botter.auth.service.IAuthRoleService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Sa-Token 权限认证接口实现
 * 优先从 UserContextHolder 获取权限，避免重复查询数据库
 *
 * @author Botter
 * @since 1.0
 */
@Slf4j
@Component
public class StpInterfaceImpl implements StpInterface {

    @Resource
    private IAuthRoleService authRoleService;

    @Resource
    private IAuthPermissionService authPermissionService;

    /**
     * 返回一个账号所拥有的权限码集合
     * 优先从 UserContextHolder 获取，没有才查数据库
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        try {
            // 优先从上下文获取（UserContextFilter 已经查过了）
            List<String> permissions = UserContextHolder.getPermissions();
            if (permissions != null && !permissions.isEmpty()) {
                log.debug("从上下文获取用户权限: userId={}, count={}", loginId, permissions.size());
                return permissions;
            }
            
            // 上下文没有，查数据库
            Long userId = Long.parseLong(loginId.toString());
            permissions = authPermissionService.getPermissionCodesByUserId(userId);
            log.debug("从数据库获取用户权限: userId={}, permissions={}", userId, permissions);
            return permissions;
        } catch (Exception e) {
            log.error("获取用户权限列表失败: loginId={}", loginId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 返回一个账号所拥有的角色标识集合
     * 优先从 UserContextHolder 获取，没有才查数据库
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        try {
            // 优先从上下文获取
            List<String> roles = UserContextHolder.getRoles();
            if (roles != null && !roles.isEmpty()) {
                log.debug("从上下文获取用户角色: userId={}, roles={}", loginId, roles);
                return roles;
            }
            
            // 上下文没有，查数据库
            Long userId = Long.parseLong(loginId.toString());
            roles = authRoleService.getRoleCodesByUserId(userId);
            log.debug("从数据库获取用户角色: userId={}, roles={}", userId, roles);
            return roles;
        } catch (Exception e) {
            log.error("获取用户角色列表失败: loginId={}", loginId, e);
            return new ArrayList<>();
        }
    }
}
