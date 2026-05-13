package com.botter.auth.service;

import com.botter.auth.entity.SysOperationLogEntity;
import com.mybatisflex.core.service.IService;

/**
 * 操作日志表 服务层
 */
public interface ISysOperationLogService extends IService<SysOperationLogEntity> {

    /**
     * 异步保存操作日志
     */
    void saveLogAsync(SysOperationLogEntity log);
}
