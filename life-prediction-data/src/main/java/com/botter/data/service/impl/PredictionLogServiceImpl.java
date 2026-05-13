package com.botter.data.service.impl;

import com.botter.data.entity.PredictionLogEntity;
import com.botter.data.mapper.PredictionLogMapper;
import com.botter.data.service.IPredictionLogService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 预测记录服务实现
 *
 * @author Botter
 */
@Service
public class PredictionLogServiceImpl extends ServiceImpl<PredictionLogMapper, PredictionLogEntity> 
        implements IPredictionLogService {

    @Override
    public PredictionLogEntity getLatestByUserId(Long userId) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", String.valueOf(userId))
                .orderBy("created_at", false)
                .limit(1);
        return getOne(query);
    }

    @Override
    public List<PredictionLogEntity> getHistoryByUserId(Long userId, int limit) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", String.valueOf(userId))
                .orderBy("created_at", false)
                .limit(limit);
        return list(query);
    }

    @Override
    public List<PredictionLogEntity> getRecentByUserId(Long userId, int days) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -days);
        Date startDate = cal.getTime();

        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", String.valueOf(userId))
                .and("created_at >= ?", startDate)
                .orderBy("created_at", false);
        return list(query);
    }
}
