package com.botter.auth.mapper;

import com.botter.auth.entity.AuthUserEntity;
import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 映射层。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
@Mapper
public interface AuthUserMapper extends BaseMapper<AuthUserEntity> {
    @Override
    default AuthUserEntity selectOneByEntityId(AuthUserEntity entity) {
        return BaseMapper.super.selectOneByEntityId(entity);
    }
}
