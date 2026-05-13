package com.botter.auth.service.impl;

import com.botter.auth.entity.SysOperationLogEntity;
import com.botter.auth.mapper.SysOperationLogMapper;
import com.botter.auth.service.ISysOperationLogService;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 操作日志表 服务层实现
 */
@Slf4j
@Service
public class SysOperationLogServiceImpl extends ServiceImpl<SysOperationLogMapper, SysOperationLogEntity> implements ISysOperationLogService {

    @Override
    @Async
    public void saveLogAsync(SysOperationLogEntity logEntity) {
        try {
            save(logEntity);
        } catch (Exception e) {
            log.error("保存操作日志失败", e);
        }
    }
}
