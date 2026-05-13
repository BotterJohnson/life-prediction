package com.botter.auth.service;

import com.botter.auth.entity.AuthUserRoleEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 用户角色关联表 服务层。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
public interface IAuthUserRoleService extends IService<AuthUserRoleEntity> {

    /**
     * 为用户分配角色
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     * @return 是否成功
     */
    boolean assignRole(Long userId, Long roleId);

    /**
     * 为用户分配多个角色
     *
     * @param userId  用户ID
     * @param roleIds 角色ID列表
     * @return 是否成功
     */
    boolean assignRoles(Long userId, List<Long> roleIds);

    /**
     * 获取用户的角色ID列表
     *
     * @param userId 用户ID
     * @return 角色ID列表
     */
    List<Long> getRoleIdsByUserId(Long userId);

    /**
     * 删除用户的所有角色关联
     *
     * @param userId 用户ID
     * @return 是否成功
     */
    boolean deleteByUserId(Long userId);
}