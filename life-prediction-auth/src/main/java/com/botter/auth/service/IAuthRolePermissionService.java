package com.botter.auth.service;

import com.botter.auth.entity.AuthRolePermissionEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 角色权限关联表 服务层。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
public interface IAuthRolePermissionService extends IService<AuthRolePermissionEntity> {

    /**
     * 根据角色ID获取权限ID列表
     *
     * @param roleId 角色ID
     * @return 权限ID列表
     */
    List<Long> getPermissionIdsByRoleId(Long roleId);

    /**
     * 根据角色ID列表获取权限ID列表
     *
     * @param roleIds 角色ID列表
     * @return 权限ID列表
     */
    List<Long> getPermissionIdsByRoleIds(List<Long> roleIds);

    /**
     * 批量保存角色权限关联
     *
     * @param roleId        角色ID
     * @param permissionIds 权限ID列表
     * @return 是否成功
     */
    boolean saveRolePermissions(Long roleId, List<Long> permissionIds);

    /**
     * 删除角色的所有权限关联
     *
     * @param roleId 角色ID
     * @return 是否成功
     */
    boolean deleteByRoleId(Long roleId);
}