package com.botter.auth.service.impl;

import com.botter.auth.converter.AuthRoleDtoToEntityConverter;
import com.botter.auth.dto.AuthRoleDTO;
import com.botter.auth.entity.AuthRoleEntity;
import com.botter.auth.mapper.AuthRoleMapper;
import com.botter.auth.service.IAuthRolePermissionService;
import com.botter.auth.service.IAuthRoleService;
import com.botter.auth.service.IAuthUserRoleService;
import com.botter.common.utils.DButils;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色表 服务层实现。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Slf4j
@Service
public class AuthRoleServiceImpl extends ServiceImpl<AuthRoleMapper, AuthRoleEntity> implements IAuthRoleService {

    @Resource
    private IAuthRolePermissionService authRolePermissionService;

    @Resource
    private IAuthUserRoleService authUserRoleService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveRoleWithPermissions(AuthRoleDTO roleDTO) {
        // 转换DTO为Entity
        AuthRoleEntity roleEntity = AuthRoleDtoToEntityConverter.INSTANCE.dtoToEntity(roleDTO);
        
        // 设置默认值
        roleEntity.setId(DButils.nextId());
        roleEntity.setStatus(1);
        roleEntity.setDeleted(0);
        roleEntity.setCreateTime(new Date());
        
        // 保存角色
        boolean success = save(roleEntity);
        if (!success) {
            log.error("保存角色失败: {}", roleDTO.getRoleCode());
            return false;
        }
        
        // 保存角色权限关联
        if (roleDTO.getPermissionIds() != null && !roleDTO.getPermissionIds().isEmpty()) {
            success = authRolePermissionService.saveRolePermissions(roleEntity.getId(), roleDTO.getPermissionIds());
            if (!success) {
                log.error("保存角色权限关联失败: roleId={}", roleEntity.getId());
                throw new RuntimeException("保存角色权限关联失败");
            }
        }
        
        log.info("角色创建成功: roleCode={}, permissionCount={}", 
                roleEntity.getRoleCode(), 
                roleDTO.getPermissionIds() != null ? roleDTO.getPermissionIds().size() : 0);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRoleWithPermissions(AuthRoleDTO roleDTO) {
        // 转换DTO为Entity
        AuthRoleEntity roleEntity = AuthRoleDtoToEntityConverter.INSTANCE.dtoToEntity(roleDTO);
        roleEntity.setUpdateTime(new Date());
        
        // 更新角色
        boolean success = updateById(roleEntity);
        if (!success) {
            log.error("更新角色失败: {}", roleDTO.getId());
            return false;
        }
        
        // 先删除原有权限关联，再保存新的
        if (roleDTO.getPermissionIds() != null) {
            authRolePermissionService.deleteByRoleId(roleEntity.getId());
            if (!roleDTO.getPermissionIds().isEmpty()) {
                success = authRolePermissionService.saveRolePermissions(roleEntity.getId(), roleDTO.getPermissionIds());
                if (!success) {
                    log.error("更新角色权限关联失败: roleId={}", roleEntity.getId());
                    throw new RuntimeException("更新角色权限关联失败");
                }
            }
        }
        
        log.info("角色更新成功: roleId={}", roleEntity.getId());
        return true;
    }

    @Override
    public AuthRoleEntity getByRoleCode(String roleCode) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(AuthRoleEntity.class)
                .where("role_code = ?", roleCode)
                .and("deleted = 0");
        return getOne(queryWrapper);
    }

    @Override
    public List<AuthRoleEntity> getRolesByUserId(Long userId) {
        // 先获取用户的角色ID列表
        List<Long> roleIds = authUserRoleService.getRoleIdsByUserId(userId);
        if (roleIds.isEmpty()) {
            return List.of();
        }
        
        // 根据角色ID列表查询角色信息
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(AuthRoleEntity.class)
                .where("deleted = 0")
                .and("status = 1")
                .in("id", roleIds.toArray());
        return list(queryWrapper);
    }

    @Override
    public List<String> getRoleCodesByUserId(Long userId) {
        List<AuthRoleEntity> roles = getRolesByUserId(userId);
        return roles.stream()
                .map(AuthRoleEntity::getRoleCode)
                .collect(Collectors.toList());
    }
}