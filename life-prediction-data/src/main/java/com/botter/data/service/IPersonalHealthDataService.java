package com.botter.data.service;

import com.botter.data.entity.PersonalHealthDataEntity;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;

import java.util.Date;
import java.util.List;

/**
 * 个人健康数据服务接口
 *
 * @author Botter
 */
public interface IPersonalHealthDataService extends IService<PersonalHealthDataEntity> {

    /**
     * 分页查询用户健康数据
     */
    Page<PersonalHealthDataEntity> pageByUserId(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 查询用户指定日期范围的健康数据
     */
    List<PersonalHealthDataEntity> getByDateRange(Long userId, Date startDate, Date endDate);

    /**
     * 获取用户最新的健康数据
     */
    PersonalHealthDataEntity getLatestByUserId(Long userId);

    /**
     * 保存健康数据（自动计算BMI）
     */
    boolean saveWithBmi(PersonalHealthDataEntity entity);

    /**
     * 获取用户健康趋势数据
     */
    List<PersonalHealthDataEntity> getHealthTrend(Long userId, Integer days);

    /**
     * 管理员分页查询所有用户健康数据
     */
    Page<PersonalHealthDataEntity> pageAll(Integer pageNum, Integer pageSize, Long userId, Date startDate, Date endDate);
}
