package com.botter.data.service;

import com.botter.data.entity.LifeExpectancyDataEntity;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * WHO生命预期数据服务接口
 *
 * @author Botter
 */
public interface ILifeExpectancyDataService extends IService<LifeExpectancyDataEntity> {

    /**
     * 分页查询
     */
    Page<LifeExpectancyDataEntity> pageQuery(Integer pageNum, Integer pageSize, String country, String region, Integer year);

    /**
     * 获取指定年份的所有国家数据
     */
    List<LifeExpectancyDataEntity> listByYear(Integer year);

    /**
     * 获取某个国家的历史数据
     */
    List<LifeExpectancyDataEntity> getHistoryByCountry(String country);

    /**
     * 获取所有地区列表
     */
    List<String> getAllRegions();

    /**
     * 获取所有年份列表
     */
    List<Integer> getAllYears();

    /**
     * 国家对比
     */
    List<LifeExpectancyDataEntity> compareCountries(List<String> countries, Integer year);
}
