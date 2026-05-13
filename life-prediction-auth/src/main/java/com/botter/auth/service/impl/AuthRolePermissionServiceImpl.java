package com.botter.auth.service.impl;

import com.botter.auth.entity.AuthRolePermissionEntity;
import com.botter.auth.mapper.AuthRolePermissionMapper;
import com.botter.auth.service.IAuthRolePermissionService;
import com.botter.common.utils.DButils;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色权限关联表 服务层实现。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Slf4j
@Service
public class AuthRolePermissionServiceImpl extends ServiceImpl<AuthRolePermissionMapper, AuthRolePermissionEntity> implements IAuthRolePermissionService {

    @Override
    public List<Long> getPermissionIdsByRoleId(Long roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select("permission_id")
                .from(AuthRolePermissionEntity.class)
                .where("role_id = ?", roleId);
        List<AuthRolePermissionEntity> list = list(queryWrapper);
        return list.stream().map(AuthRolePermissionEntity::getPermissionId).toList();
    }

    @Override
    public List<Long> getPermissionIdsByRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return new ArrayList<>();
        }
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select("permission_id")
                .from(AuthRolePermissionEntity.class)
                .in("role_id", roleIds);
        List<AuthRolePermissionEntity> list = list(queryWrapper);
        return list.stream()
                .map(AuthRolePermissionEntity::getPermissionId)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveRolePermissions(Long roleId, List<Long> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return false;
        }
        List<AuthRolePermissionEntity> entities = new ArrayList<>();
        Date now = new Date();
        for (Long permissionId : permissionIds) {
            AuthRolePermissionEntity entity = new AuthRolePermissionEntity();
            entity.setId(DButils.nextId());
            entity.setRoleId(roleId);
            entity.setPermissionId(permissionId);
            entity.setCreateTime(now);
            entities.add(entity);
        }
        return saveBatch(entities);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByRoleId(Long roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(AuthRolePermissionEntity.class)
                .where("role_id = ?", roleId);
        return remove(queryWrapper);
    }
}
