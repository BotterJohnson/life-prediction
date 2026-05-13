package com.botter.data.service;

import com.botter.data.entity.HealthCheckupReportEntity;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 体检报告服务接口
 *
 * @author Botter
 */
public interface IHealthCheckupReportService extends IService<HealthCheckupReportEntity> {

    /**
     * 分页查询用户体检报告
     */
    Page<HealthCheckupReportEntity> pageByUserId(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取用户最新的体检报告
     */
    HealthCheckupReportEntity getLatestByUserId(Long userId);

    /**
     * 获取用户所有体检报告
     */
    List<HealthCheckupReportEntity> listByUserId(Long userId);

    /**
     * 管理员分页查询所有体检报告
     */
    Page<HealthCheckupReportEntity> pageAll(Integer pageNum, Integer pageSize, Long userId, String riskLevel);
}
