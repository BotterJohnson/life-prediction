package com.botter.data.service.impl;

import com.botter.data.entity.PersonalHealthDataEntity;
import com.botter.data.mapper.PersonalHealthDataMapper;
import com.botter.data.service.IPersonalHealthDataService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 个人健康数据服务实现
 *
 * @author Botter
 */
@Service
public class PersonalHealthDataServiceImpl extends ServiceImpl<PersonalHealthDataMapper, PersonalHealthDataEntity>
        implements IPersonalHealthDataService {

    @Override
    public Page<PersonalHealthDataEntity> pageByUserId(Long userId, Integer pageNum, Integer pageSize) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0")
                .orderBy("record_date", false);
        return page(Page.of(pageNum, pageSize), query);
    }

    @Override
    public List<PersonalHealthDataEntity> getByDateRange(Long userId, Date startDate, Date endDate) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0");

        if (startDate != null) {
            query.and("record_date >= ?", startDate);
        }
        if (endDate != null) {
            query.and("record_date <= ?", endDate);
        }

        query.orderBy("record_date", true);
        return list(query);
    }

    @Override
    public PersonalHealthDataEntity getLatestByUserId(Long userId) {
        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("deleted = 0")
                .orderBy("record_date", false)
                .limit(1);
        return getOne(query);
    }

    @Override
    public boolean saveWithBmi(PersonalHealthDataEntity entity) {
        // 自动计算BMI
        if (entity.getHeight() != null && entity.getWeight() != null
                && entity.getHeight().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal heightM = entity.getHeight().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal bmi = entity.getWeight().divide(heightM.multiply(heightM), 2, RoundingMode.HALF_UP);
            entity.setBmi(bmi);
        }

        if (entity.getCreateTime() == null) {
            entity.setCreateTime(new Date());
        }
        entity.setUpdateTime(new Date());
        entity.setDeleted(0);

        return save(entity);
    }

    @Override
    public List<PersonalHealthDataEntity> getHealthTrend(Long userId, Integer days) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -days);
        Date startDate = calendar.getTime();

        QueryWrapper query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("record_date >= ?", startDate)
                .and("deleted = 0")
                .orderBy("record_date", true);
        return list(query);
    }

    @Override
    public Page<PersonalHealthDataEntity> pageAll(Integer pageNum, Integer pageSize, Long userId, Date startDate, Date endDate) {
        QueryWrapper query = QueryWrapper.create()
                .where("deleted = 0");

        if (userId != null) {
            query.and("user_id = ?", userId);
        }
        if (startDate != null) {
            query.and("record_date >= ?", startDate);
        }
        if (endDate != null) {
            query.and("record_date <= ?", endDate);
        }

        query.orderBy("record_date", false);
        return page(Page.of(pageNum, pageSize), query);
    }
}
