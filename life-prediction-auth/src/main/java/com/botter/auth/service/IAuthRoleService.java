package com.botter.auth.service;

import com.botter.auth.dto.AuthRoleDTO;
import com.botter.auth.entity.AuthRoleEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 角色表 服务层。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
public interface IAuthRoleService extends IService<AuthRoleEntity> {

    /**
     * 新增角色并关联权限
     *
     * @param roleDTO 角色信息（包含权限ID列表）
     * @return 是否成功
     */
    boolean saveRoleWithPermissions(AuthRoleDTO roleDTO);

    /**
     * 更新角色并关联权限
     *
     * @param roleDTO 角色信息（包含权限ID列表）
     * @return 是否成功
     */
    boolean updateRoleWithPermissions(AuthRoleDTO roleDTO);

    /**
     * 根据角色编码查询角色
     *
     * @param roleCode 角色编码
     * @return 角色实体
     */
    AuthRoleEntity getByRoleCode(String roleCode);

    /**
     * 根据用户ID获取角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<AuthRoleEntity> getRolesByUserId(Long userId);

    /**
     * 根据用户ID获取角色编码列表
     *
     * @param userId 用户ID
     * @return 角色编码列表
     */
    List<String> getRoleCodesByUserId(Long userId);
}