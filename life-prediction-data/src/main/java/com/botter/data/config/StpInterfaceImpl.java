package com.botter.data.config;

import cn.dev33.satoken.stp.StpInterface;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sa-Token 权限认证接口实现
 * 通过调用Auth服务获取用户的角色和权限信息
 *
 * @author Botter
 */
@Slf4j
@Component
public class StpInterfaceImpl implements StpInterface {

    /**
     * 权限缓存（简单实现，生产环境建议使用Redis）
     */
    private static final Map<String, List<String>> PERMISSION_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, List<String>> ROLE_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        String key = loginId.toString();
        // 从缓存获取
        if (PERMISSION_CACHE.containsKey(key)) {
            return PERMISSION_CACHE.get(key);
        }

        try {
            // 这里可以通过Feign或RestTemplate调用Auth服务获取权限
            // 简化实现：直接返回基础权限，实际应调用auth服务
            List<String> permissions = getPermissionsFromAuthService(loginId);
            PERMISSION_CACHE.put(key, permissions);
            return permissions;
        } catch (Exception e) {
            log.error("获取用户权限失败: loginId={}", loginId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        String key = loginId.toString();
        if (ROLE_CACHE.containsKey(key)) {
            return ROLE_CACHE.get(key);
        }

        try {
            List<String> roles = getRolesFromAuthService(loginId);
            ROLE_CACHE.put(key, roles);
            return roles;
        } catch (Exception e) {
            log.error("获取用户角色失败: loginId={}", loginId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 从Auth服务获取权限（实际项目中应使用Feign调用）
     */
    private List<String> getPermissionsFromAuthService(Object loginId) {
        // TODO: 实际项目中通过Feign调用Auth服务
        // 这里返回默认权限，确保基本功能可用
        List<String> defaultPermissions = new ArrayList<>();
        defaultPermissions.add("data:country:view");
        defaultPermissions.add("data:personal:view:self");
        defaultPermissions.add("data:personal:edit:self");
        defaultPermissions.add("data:personal:delete:self");
        defaultPermissions.add("data:checkup:view:self");
        defaultPermissions.add("data:checkup:upload:self");
        return defaultPermissions;
    }

    /**
     * 从Auth服务获取角色
     */
    private List<String> getRolesFromAuthService(Object loginId) {
        List<String> defaultRoles = new ArrayList<>();
        defaultRoles.add("normal_user");
        return defaultRoles;
    }

    /**
     * 清除用户缓存
     */
    public static void clearCache(String loginId) {
        PERMISSION_CACHE.remove(loginId);
        ROLE_CACHE.remove(loginId);
    }

    /**
     * 清除所有缓存
     */
    public static void clearAllCache() {
        PERMISSION_CACHE.clear();
        ROLE_CACHE.clear();
    }
}
