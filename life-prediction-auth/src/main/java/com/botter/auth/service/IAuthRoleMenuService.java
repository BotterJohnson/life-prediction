package com.botter.auth.service;

import com.botter.auth.entity.AuthRoleMenuEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 角色菜单关联服务接口
 */
public interface IAuthRoleMenuService extends IService<AuthRoleMenuEntity> {

    boolean saveRoleMenus(Long menuId, List<Long> roleIds, String operator);

    boolean deleteByMenuId(Long menuId);

    List<Long> getRoleIdsByMenuId(Long menuId);

    List<Long> getMenuIdsByRoleId(Long roleId);

    List<Long> getMenuIdsByRoleIds(List<Long> roleIds);
}
