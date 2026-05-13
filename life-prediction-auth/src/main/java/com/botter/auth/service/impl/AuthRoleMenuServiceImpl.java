package com.botter.auth.service.impl;

import com.botter.auth.entity.AuthRoleMenuEntity;
import com.botter.auth.mapper.AuthRoleMenuMapper;
import com.botter.auth.service.IAuthRoleMenuService;
import com.botter.common.utils.DButils;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色菜单关联服务实现
 */
@Slf4j
@Service
public class AuthRoleMenuServiceImpl extends ServiceImpl<AuthRoleMenuMapper, AuthRoleMenuEntity>
        implements IAuthRoleMenuService {

    @Override
    public boolean saveRoleMenus(Long menuId, List<Long> roleIds, String operator) {
        if (roleIds == null || roleIds.isEmpty()) {
            return true;
        }

        List<AuthRoleMenuEntity> entities = new ArrayList<>();
        Date now = new Date();

        for (Long roleId : roleIds) {
            AuthRoleMenuEntity entity = new AuthRoleMenuEntity();
            entity.setId(DButils.nextId());
            entity.setMenuId(menuId);
            entity.setRoleId(roleId);
            entity.setIsActive(1);
            entity.setCreatedBy(operator);
            entity.setCreatedAt(now);
            entities.add(entity);
        }

        return saveBatch(entities);
    }

    @Override
    public boolean deleteByMenuId(Long menuId) {
        QueryWrapper wrapper = QueryWrapper.create()
                .where("menu_id = ?", menuId);
        return remove(wrapper);
    }

    @Override
    public List<Long> getRoleIdsByMenuId(Long menuId) {
        QueryWrapper wrapper = QueryWrapper.create()
                .select("role_id")
                .from(AuthRoleMenuEntity.class)
                .where("menu_id = ?", menuId)
                .and("is_active = 1");

        return list(wrapper).stream()
                .map(AuthRoleMenuEntity::getRoleId)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> getMenuIdsByRoleId(Long roleId) {
        QueryWrapper wrapper = QueryWrapper.create()
                .select("menu_id")
                .from(AuthRoleMenuEntity.class)
                .where("role_id = ?", roleId)
                .and("is_active = 1");

        return list(wrapper).stream()
                .map(AuthRoleMenuEntity::getMenuId)
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> getMenuIdsByRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return new ArrayList<>();
        }

        QueryWrapper wrapper = QueryWrapper.create()
                .select("DISTINCT menu_id")
                .from(AuthRoleMenuEntity.class)
                .in("role_id", roleIds)
                .and("is_active = 1");

        return list(wrapper).stream()
                .map(AuthRoleMenuEntity::getMenuId)
                .distinct()
                .collect(Collectors.toList());
    }
}
