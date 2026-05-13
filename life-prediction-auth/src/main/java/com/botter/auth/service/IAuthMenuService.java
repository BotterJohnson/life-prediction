package com.botter.auth.service;

import com.botter.auth.dto.AuthMenuDTO;
import com.botter.auth.entity.AuthMenuEntity;
import com.botter.auth.vo.MenuTreeVO;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 菜单服务层
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
public interface IAuthMenuService extends IService<AuthMenuEntity> {

    /**
     * 新增菜单并关联角色
     */
    boolean saveMenuWithRoles(AuthMenuDTO menuDTO);

    /**
     * 更新菜单并关联角色
     */
    boolean updateMenuWithRoles(AuthMenuDTO menuDTO);

    /**
     * 根据用户ID获取菜单树
     */
    List<MenuTreeVO> getMenuTreeByUserId(Long userId);

    /**
     * 获取所有菜单树（管理员用）
     */
    List<MenuTreeVO> getAllMenuTree();

    /**
     * 删除菜单（同时删除角色关联）
     */
    boolean deleteMenu(Long menuId);
}