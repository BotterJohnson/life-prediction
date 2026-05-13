package com.botter.auth.service;

import com.botter.auth.entity.SysLoginLogEntity;
import com.mybatisflex.core.service.IService;

/**
 * 登录日志表 服务层
 */
public interface ISysLoginLogService extends IService<SysLoginLogEntity> {

    /**
     * 记录登录日志
     */
    void recordLoginLog(Long userId, String username, String loginType, boolean success, String message);

    /**
     * 记录注册日志
     */
    void recordRegisterLog(Long userId, String username, boolean success, String message);
}
