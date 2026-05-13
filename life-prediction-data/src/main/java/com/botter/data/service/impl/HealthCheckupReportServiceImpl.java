package com.botter.data.service.impl;

import com.botter.data.entity.HealthCheckupReportEntity;
import com.botter.data.mapper.HealthCheckupReportMapper;
import com.botter.data.service.IHealthCheckupReportService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 体检报告服务实现
 *
 * @author Botter
 */
@Service
public class HealthCheckupReportServiceImpl extends ServiceImpl<HealthCheckupReportMapper, HealthCheckupReportEntity>
        implements IHealthCheckupReportService {

    @Override
    public Page<HealthCheckupReportEntity> pageByUserId(Long userId, Integer pageNum, Integer pageSize) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0")
                .orderBy("checkup_date", false);
        return page(Page.of(pageNum, pageSize), query);
    }

    @Override
    public HealthCheckupReportEntity getLatestByUserId(Long userId) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0")
                .orderBy("checkup_date", false)
                .limit(1);
        return getOne(query);
    }

    @Override
    public List<HealthCheckupReportEntity> listByUserId(Long userId) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0")
                .orderBy("checkup_date", false);
        return list(query);
    }

    @Override
    public Page<HealthCheckupReportEntity> pageAll(Integer pageNum, Integer pageSize, Long userId, String riskLevel) {
        QueryWrapper query = QueryWrapper.create()
                .where("deleted = 0");

        if (userId != null) {
            query.and("user_id = ?", userId);
        }
        if (riskLevel != null && !riskLevel.isEmpty()) {
            query.and("risk_level = ?", riskLevel);
        }

        query.orderBy("checkup_date", false);
        return page(Page.of(pageNum, pageSize), query);
    }
}
