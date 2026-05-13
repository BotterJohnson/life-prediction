package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.botter.common.entity.Result;
import com.botter.data.service.IResearcherService;
import com.botter.data.vo.AnalysisResultVO;
import com.botter.data.vo.TrendDataVO;
import com.botter.data.vo.CohortDataVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 研究员专用控制器
 * 提供公共卫生研究、数据分析、政策参考等功能
 * 所有数据均经过脱敏处理
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/v2/researcher")
public class ResearcherController {

    @Resource
    private IResearcherService researcherService;

    /**
     * 获取脱敏统计分析数据
     * 用于公共卫生研究
     */
    @SaCheckRole("researcher")
    @GetMapping("/analysis")
    public Result<AnalysisResultVO> getAnalysisData(
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String region,
            @RequestParam(defaultValue = "2023") Integer year) {
        AnalysisResultVO result = researcherService.getAnalysisData(ageGroup, region, year);
        return Result.success(result);
    }

    /**
     * 获取健康趋势分析
     * 分析不同年龄段、地区的健康指标变化趋势
     */
    @SaCheckRole("researcher")
    @GetMapping("/trends")
    public Result<List<TrendDataVO>> getTrends(
            @RequestParam(required = false) String indicator,
            @RequestParam(defaultValue = "5") Integer years) {
        List<TrendDataVO> trends = researcherService.getHealthTrends(indicator, years);
        return Result.success(trends);
    }

    /**
     * 导出研究数据（脱敏）
     * 支持CSV/Excel格式导出
     */
    @SaCheckRole("researcher")
    @PostMapping("/export")
    public Result<Map<String, Object>> exportData(
            @RequestBody Map<String, Object> exportParams) {
        Map<String, Object> result = researcherService.exportResearchData(exportParams);
        return Result.success(result);
    }

    /**
     * 队列研究数据查询
     * 按条件筛选符合研究标准的样本数据
     */
    @SaCheckRole("researcher")
    @GetMapping("/cohort")
    public Result<CohortDataVO> getCohortData(
            @RequestParam(required = false) Integer minAge,
            @RequestParam(required = false) Integer maxAge,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(defaultValue = "1000") Integer sampleSize) {
        CohortDataVO cohortData = researcherService.getCohortData(minAge, maxAge, riskLevel, sampleSize);
        return Result.success(cohortData);
    }

    /**
     * 因素相关性分析
     * 分析各健康因素与预期寿命的相关性
     */
    @SaCheckRole("researcher")
    @GetMapping("/correlation")
    public Result<Map<String, Object>> getCorrelationAnalysis(
            @RequestParam(required = false) List<String> factors) {
        Map<String, Object> correlation = researcherService.getCorrelationAnalysis(factors);
        return Result.success(correlation);
    }

    /**
     * 获取区域健康对比数据
     * 对比不同国家/地区的健康水平
     */
    @SaCheckRole("researcher")
    @GetMapping("/region-compare")
    public Result<Map<String, Object>> getRegionComparison(
            @RequestParam List<String> regions,
            @RequestParam(defaultValue = "2023") Integer year) {
        Map<String, Object> comparison = researcherService.getRegionComparison(regions, year);
        return Result.success(comparison);
    }
}
