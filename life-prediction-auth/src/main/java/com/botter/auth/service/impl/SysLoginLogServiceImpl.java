package com.botter.auth.service.impl;

import com.botter.auth.entity.SysLoginLogEntity;
import com.botter.auth.mapper.SysLoginLogMapper;
import com.botter.auth.service.ISysLoginLogService;
import com.botter.common.utils.RequestUtils;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 登录日志表 服务层实现
 */
@Slf4j
@Service
public class SysLoginLogServiceImpl extends ServiceImpl<SysLoginLogMapper, SysLoginLogEntity> implements ISysLoginLogService {

    @Override
    @Async
    public void recordLoginLog(Long userId, String username, String loginType, boolean success, String message) {
        try {
            SysLoginLogEntity logEntity = new SysLoginLogEntity();
            logEntity.setUserId(userId);
            logEntity.setUsername(username);
            logEntity.setLoginType(loginType);
            logEntity.setIp(RequestUtils.getClientIp());
            logEntity.setBrowser(RequestUtils.getBrowser());
            logEntity.setOs(RequestUtils.getOS());
            logEntity.setDevice(RequestUtils.getDeviceType());
            logEntity.setStatus(success ? 1 : 0);
            logEntity.setMessage(message);
            logEntity.setCreateTime(new Date());
            save(logEntity);
            log.debug("登录日志记录成功: userId={}, username={}, status={}", userId, username, success);
        } catch (Exception e) {
            log.error("记录登录日志失败", e);
        }
    }

    @Override
    @Async
    public void recordRegisterLog(Long userId, String username, boolean success, String message) {
        try {
            SysLoginLogEntity logEntity = new SysLoginLogEntity();
            logEntity.setUserId(userId);
            logEntity.setUsername(username);
            logEntity.setLoginType("register");
            logEntity.setIp(RequestUtils.getClientIp());
            logEntity.setBrowser(RequestUtils.getBrowser());
            logEntity.setOs(RequestUtils.getOS());
            logEntity.setDevice(RequestUtils.getDeviceType());
            logEntity.setStatus(success ? 1 : 0);
            logEntity.setMessage(message);
            logEntity.setCreateTime(new Date());
            save(logEntity);
            log.debug("注册日志记录成功: userId={}, username={}, status={}", userId, username, success);
        } catch (Exception e) {
            log.error("记录注册日志失败", e);
        }
    }
}
