package com.botter.auth.service.impl;

import com.botter.auth.entity.AuthUserRoleEntity;
import com.botter.auth.mapper.AuthUserRoleMapper;
import com.botter.auth.service.IAuthUserRoleService;
import com.botter.common.utils.DButils;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 用户角色关联表 服务层实现。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Slf4j
@Service
public class AuthUserRoleServiceImpl extends ServiceImpl<AuthUserRoleMapper, AuthUserRoleEntity> implements IAuthUserRoleService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignRole(Long userId, Long roleId) {
        AuthUserRoleEntity entity = new AuthUserRoleEntity();
        entity.setId(DButils.nextId());
        entity.setUserId(userId);
        entity.setRoleId(roleId);
        entity.setCreateTime(new Date());
        entity.setEffectiveTime(new Date());
        return save(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignRoles(Long userId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return false;
        }
        List<AuthUserRoleEntity> entities = new ArrayList<>();
        Date now = new Date();
        for (Long roleId : roleIds) {
            AuthUserRoleEntity entity = new AuthUserRoleEntity();
            entity.setId(DButils.nextId());
            entity.setUserId(userId);
            entity.setRoleId(roleId);
            entity.setCreateTime(now);
            entity.setEffectiveTime(now);
            entities.add(entity);
        }
        return saveBatch(entities);
    }

    @Override
    public List<Long> getRoleIdsByUserId(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select("role_id")
                .from(AuthUserRoleEntity.class)
                .where("user_id = ?", userId);
        List<AuthUserRoleEntity> list = list(queryWrapper);
        return list.stream().map(AuthUserRoleEntity::getRoleId).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByUserId(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(AuthUserRoleEntity.class)
                .where("user_id = ?", userId);
        return remove(queryWrapper);
    }
}