package com.botter.auth.service.impl;

import com.botter.auth.entity.AuthPermissionEntity;
import com.botter.auth.mapper.AuthPermissionMapper;
import com.botter.auth.service.IAuthPermissionService;
import com.botter.auth.service.IAuthRolePermissionService;
import com.botter.auth.service.IAuthUserRoleService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 权限服务实现
 */
@Slf4j
@Service
public class AuthPermissionServiceImpl extends ServiceImpl<AuthPermissionMapper, AuthPermissionEntity>
        implements IAuthPermissionService {

    @Resource
    private IAuthUserRoleService authUserRoleService;

    @Resource
    private IAuthRolePermissionService authRolePermissionService;

    @Override
    public List<String> getPermissionCodesByIds(List<Long> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return new ArrayList<>();
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .select("permission_code")
                .from(AuthPermissionEntity.class)
                .in("id", permissionIds)
                .and("deleted = 0")
                .and("status = 1");

        List<AuthPermissionEntity> list = list(queryWrapper);
        return list.stream()
                .map(AuthPermissionEntity::getPermissionCode)
                .collect(Collectors.toList());
    }

    @Override
    public List<String> getPermissionCodesByUserId(Long userId) {
        List<Long> roleIds = authUserRoleService.getRoleIdsByUserId(userId);
        if (roleIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> permissionIds = authRolePermissionService.getPermissionIdsByRoleIds(roleIds);
        if (permissionIds.isEmpty()) {
            return new ArrayList<>();
        }

        return getPermissionCodesByIds(permissionIds);
    }
}
