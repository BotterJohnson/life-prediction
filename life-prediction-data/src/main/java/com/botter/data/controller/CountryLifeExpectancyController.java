package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.botter.common.entity.Result;
import com.botter.data.entity.LifeExpectancyDataEntity;
import com.botter.data.service.ILifeExpectancyDataService;
import com.mybatisflex.core.paginate.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 国家寿命数据控制器
 * 基于 life_expectancy_data 表（WHO数据集）
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/country")
public class CountryLifeExpectancyController {

    @Resource
    private ILifeExpectancyDataService lifeExpectancyDataService;

    /**
     * 分页查询国家寿命数据
     */
    @SaCheckPermission("data:country:view")
    @GetMapping("/page")
    public Result<Page<LifeExpectancyDataEntity>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) Integer year) {
        Page<LifeExpectancyDataEntity> page = lifeExpectancyDataService.pageQuery(pageNum, pageSize, country, region, year);
        return Result.success(page);
    }

    /**
     * 获取国家历史数据（用于趋势分析）
     */
    @SaCheckPermission("data:country:view")
    @GetMapping("/history/{country}")
    public Result<List<LifeExpectancyDataEntity>> getHistory(@PathVariable String country) {
        List<LifeExpectancyDataEntity> list = lifeExpectancyDataService.getHistoryByCountry(country);
        return Result.success(list);
    }

    /**
     * 获取所有区域列表
     */
    @SaCheckLogin
    @GetMapping("/regions")
    public Result<List<String>> getRegions() {
        List<String> regions = lifeExpectancyDataService.getAllRegions();
        return Result.success(regions);
    }

    /**
     * 获取所有年份列表
     */
    @SaCheckLogin
    @GetMapping("/years")
    public Result<List<Integer>> getYears() {
        List<Integer> years = lifeExpectancyDataService.getAllYears();
        return Result.success(years);
    }

    /**
     * 国家数据对比分析
     */
    @SaCheckPermission("data:country:compare")
    @PostMapping("/compare")
    public Result<List<LifeExpectancyDataEntity>> compare(
            @RequestBody List<String> countries,
            @RequestParam(defaultValue = "2015") Integer year) {
        if (countries == null || countries.isEmpty()) {
            return Result.fail("请选择要对比的国家");
        }
        if (countries.size() > 10) {
            return Result.fail("最多支持10个国家对比");
        }
        List<LifeExpectancyDataEntity> list = lifeExpectancyDataService.compareCountries(countries, year);
        return Result.success(list);
    }

    /**
     * 获取指定年份所有国家数据（用于地球可视化）
     */
    @SaCheckPermission("data:country:view")
    @GetMapping("/region-stats")
    public Result<Map<String, Object>> getRegionStats(@RequestParam(defaultValue = "2015") Integer year) {
        List<LifeExpectancyDataEntity> list = lifeExpectancyDataService.listByYear(year);

        Map<String, Object> result = new HashMap<>();
        result.put("year", year);
        result.put("data", list);
        result.put("total", list.size());

        return Result.success(result);
    }

    /**
     * 根据ID获取详情
     */
    @SaCheckPermission("data:country:view")
    @GetMapping("/{id}")
    public Result<LifeExpectancyDataEntity> getById(@PathVariable Integer id) {
        LifeExpectancyDataEntity entity = lifeExpectancyDataService.getById(id);
        if (entity == null) {
            return Result.fail("数据不存在");
        }
        return Result.success(entity);
    }
}
