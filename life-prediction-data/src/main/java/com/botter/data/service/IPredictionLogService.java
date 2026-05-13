package com.botter.data.service;

import com.botter.data.entity.PredictionLogEntity;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 预测记录服务接口
 *
 * @author Botter
 */
public interface IPredictionLogService extends IService<PredictionLogEntity> {

    /**
     * 获取用户最新的预测记录
     *
     * @param userId 用户ID
     * @return 最新预测记录
     */
    PredictionLogEntity getLatestByUserId(Long userId);

    /**
     * 获取用户的预测历史
     *
     * @param userId 用户ID
     * @param limit  限制数量
     * @return 预测历史列表
     */
    List<PredictionLogEntity> getHistoryByUserId(Long userId, int limit);

    /**
     * 获取用户指定天数内的预测记录
     *
     * @param userId 用户ID
     * @param days   天数
     * @return 预测记录列表
     */
    List<PredictionLogEntity> getRecentByUserId(Long userId, int days);
}
