package com.botter.auth.service;


import com.botter.auth.entity.AuthUserEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 用户表 服务层。
 *
 * @author mybatis-flex-helper automatic generation
 * @since 1.0
 */
public interface IAuthUserService extends IService<AuthUserEntity> {

    Boolean register(AuthUserEntity authUser);

    Boolean login(AuthUserEntity authUser);

    boolean checkLogin(String loginId);

    /**
     * 根据Entity查找数据
     */
   AuthUserEntity findByAuthUserEntity(AuthUserEntity authUserEntity);

    boolean removeBatch(List<AuthUserEntity> authUserList);

    List<AuthUserEntity> selectListByCondition(AuthUserEntity authUser);

    boolean changePassword(Long userId, String oldPassword, String newPassword);

    boolean resetPassword(Long userId, String newPassword);
}