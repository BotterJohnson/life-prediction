package com.botter.auth.service.impl;

import com.botter.auth.context.UserContextHolder;
import com.botter.auth.dto.AuthMenuDTO;
import com.botter.auth.entity.AuthMenuEntity;
import com.botter.auth.mapper.AuthMenuMapper;
import com.botter.auth.service.IAuthMenuService;
import com.botter.auth.service.IAuthRoleMenuService;
import com.botter.auth.service.IAuthRoleService;
import com.botter.auth.vo.MenuTreeVO;
import com.botter.common.utils.DButils;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜单服务实现
 */
@Slf4j
@Service
public class AuthMenuServiceImpl extends ServiceImpl<AuthMenuMapper, AuthMenuEntity> implements IAuthMenuService {

    @Resource
    private AuthMenuMapper authMenuMapper;

    @Resource
    private IAuthRoleMenuService authRoleMenuService;

    @Resource
    private IAuthRoleService authRoleService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveMenuWithRoles(AuthMenuDTO menuDTO) {
        String operator = UserContextHolder.getUsername();
        Date now = new Date();

        AuthMenuEntity entity = new AuthMenuEntity();
        entity.setId(DButils.nextId());
        entity.setParentId(menuDTO.getParentId() != null ? menuDTO.getParentId() : 0L);
        entity.setMenuName(menuDTO.getMenuName());
        entity.setMenuCodeUni(menuDTO.getMenuCodeUni());
        entity.setType(menuDTO.getType());
        entity.setPath(menuDTO.getPath());
        entity.setSortLevel(menuDTO.getSortLevel() != null ? menuDTO.getSortLevel() : 0);
        entity.setIcon(menuDTO.getIcon());
        entity.setVisible(menuDTO.getVisible() != null ? menuDTO.getVisible() : 1);
        entity.setStatus(menuDTO.getStatus() != null ? menuDTO.getStatus() : 1);
        entity.setCreatedBy(operator);
        entity.setCreatedAt(now);

        boolean success = save(entity);
        if (!success) {
            log.error("保存菜单失败: {}", menuDTO.getMenuName());
            return false;
        }

        if (menuDTO.getRoleIds() != null && !menuDTO.getRoleIds().isEmpty()) {
            success = authRoleMenuService.saveRoleMenus(entity.getId(), menuDTO.getRoleIds(), operator);
            if (!success) {
                throw new RuntimeException("保存角色菜单关联失败");
            }
        }

        log.info("菜单创建成功: menuId={}, menuName={}", entity.getId(), entity.getMenuName());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMenuWithRoles(AuthMenuDTO menuDTO) {
        if (menuDTO.getId() == null) {
            throw new IllegalArgumentException("菜单ID不能为空");
        }

        String operator = UserContextHolder.getUsername();
        AuthMenuEntity entity = getById(menuDTO.getId());
        if (entity == null) {
            throw new RuntimeException("菜单不存在");
        }

        if (menuDTO.getParentId() != null) {
            entity.setParentId(menuDTO.getParentId());
        }
        if (menuDTO.getMenuName() != null) {
            entity.setMenuName(menuDTO.getMenuName());
        }
        if (menuDTO.getMenuCodeUni() != null) {
            entity.setMenuCodeUni(menuDTO.getMenuCodeUni());
        }
        if (menuDTO.getType() != null) {
            entity.setType(menuDTO.getType());
        }
        if (menuDTO.getPath() != null) {
            entity.setPath(menuDTO.getPath());
        }
        if (menuDTO.getSortLevel() != null) {
            entity.setSortLevel(menuDTO.getSortLevel());
        }
        if (menuDTO.getIcon() != null) {
            entity.setIcon(menuDTO.getIcon());
        }
        if (menuDTO.getVisible() != null) {
            entity.setVisible(menuDTO.getVisible());
        }
        if (menuDTO.getStatus() != null) {
            entity.setStatus(menuDTO.getStatus());
        }
        entity.setUpdatedBy(operator);
        entity.setUpdatedAt(new Date().toString());

        boolean success = updateById(entity);
        if (!success) {
            return false;
        }

        if (menuDTO.getRoleIds() != null) {
            authRoleMenuService.deleteByMenuId(menuDTO.getId());
            if (!menuDTO.getRoleIds().isEmpty()) {
                authRoleMenuService.saveRoleMenus(menuDTO.getId(), menuDTO.getRoleIds(), operator);
            }
        }

        log.info("菜单更新成功: menuId={}", menuDTO.getId());
        return true;
    }

    @Override
    public List<MenuTreeVO> getMenuTreeByUserId(Long userId) {
        List<String> roleCodes = UserContextHolder.getRoles();
        log.info("获取菜单 - userId: {}, 上下文角色: {}", userId, roleCodes);

        if (roleCodes == null || roleCodes.isEmpty()) {
            log.info("上下文无角色数据，从数据库查询");
            roleCodes = authRoleService.getRoleCodesByUserId(userId);
        }

        if (roleCodes == null || roleCodes.isEmpty()) {
            log.info("用户无角色，返回空菜单");
            return new ArrayList<>();
        }

        List<AuthMenuEntity> menus = authMenuMapper.selectMenusByRoleCodes(roleCodes);
        log.info("查询到菜单数量: {}", menus.size());
        return buildMenuTree(menus);
    }

    @Override
    public List<MenuTreeVO> getAllMenuTree() {
        List<AuthMenuEntity> menus = authMenuMapper.selectAllMenus();
        return buildMenuTree(menus);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMenu(Long menuId) {
        authRoleMenuService.deleteByMenuId(menuId);
        return removeById(menuId);
    }

    private List<MenuTreeVO> buildMenuTree(List<AuthMenuEntity> menus) {
        Map<Long, MenuTreeVO> menuMap = new HashMap<>();
        List<MenuTreeVO> rootMenus = new ArrayList<>();

        for (AuthMenuEntity menu : menus) {
            MenuTreeVO vo = new MenuTreeVO();
            vo.setId(menu.getId());
            vo.setParentId(menu.getParentId());
            vo.setMenuName(menu.getMenuName());
            vo.setMenuCode(menu.getMenuCodeUni());
            vo.setType(menu.getType() != null ? menu.getType().toString() : null);
            vo.setPath(menu.getPath());
            vo.setIcon(menu.getIcon());
            vo.setSortLevel(menu.getSortLevel());
            vo.setVisible(menu.getVisible());
            vo.setStatus(menu.getStatus());
            vo.setTranslateEn(menu.getTranslateEn());
            vo.setChildren(new ArrayList<>());
            menuMap.put(menu.getId(), vo);
        }

        for (MenuTreeVO vo : menuMap.values()) {
            if (vo.getParentId() == null || vo.getParentId() == 0) {
                rootMenus.add(vo);
            } else {
                MenuTreeVO parent = menuMap.get(vo.getParentId());
                if (parent != null) {
                    parent.getChildren().add(vo);
                } else {
                    rootMenus.add(vo);
                }
            }
        }

        sortMenuTree(rootMenus);
        return rootMenus;
    }

    private void sortMenuTree(List<MenuTreeVO> menus) {
        menus.sort(Comparator
                .comparingInt((MenuTreeVO m) -> m.getSortLevel() != null ? m.getSortLevel() : 0)
                .thenComparingLong(m -> m.getId() != null ? m.getId() : 0L));

        for (MenuTreeVO menu : menus) {
            if (menu.getChildren() != null && !menu.getChildren().isEmpty()) {
                sortMenuTree(menu.getChildren());
            }
        }
    }
}
