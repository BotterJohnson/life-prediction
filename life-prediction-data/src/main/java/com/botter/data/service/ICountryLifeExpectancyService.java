package com.botter.data.service;

import com.botter.data.entity.CountryLifeExpectancyEntity;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * 国家寿命数据服务接口
 *
 * @author Botter
 */
public interface ICountryLifeExpectancyService extends IService<CountryLifeExpectancyEntity> {

    /**
     * 分页查询国家寿命数据
     */
    Page<CountryLifeExpectancyEntity> pageQuery(Integer pageNum, Integer pageSize, String countryCode, String region, Integer year);

    /**
     * 根据国家代码查询历史数据
     */
    List<CountryLifeExpectancyEntity> getHistoryByCountry(String countryCode);

    /**
     * 获取所有区域列表
     */
    List<String> getAllRegions();

    /**
     * 获取所有年份列表
     */
    List<Integer> getAllYears();

    /**
     * 国家数据对比
     */
    List<CountryLifeExpectancyEntity> compareCountries(List<String> countryCodes, Integer year);

    /**
     * 获取指定年份的区域统计
     */
    List<CountryLifeExpectancyEntity> getRegionStats(Integer year);
}
