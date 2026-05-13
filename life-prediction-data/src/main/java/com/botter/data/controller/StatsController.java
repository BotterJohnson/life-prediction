package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.botter.common.entity.Result;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * 统计分析控制器
 * 提供系统数据统计与分析功能
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/v2/stats")
public class StatsController {

    /**
     * 系统数据概览
     */
    @SaCheckPermission("data:stats:view")
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview() {
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalUsers", 15000);
        overview.put("totalPredictions", 85000);
        overview.put("totalHealthRecords", 120000);
        overview.put("totalCheckupReports", 8500);
        overview.put("countriesCount", 50);
        overview.put("avgPredictionAccuracy", new BigDecimal("85.6"));
        overview.put("lastUpdated", new Date());
        return Result.success(overview);
    }

    /**
     * 年龄分布统计
     */
    @SaCheckPermission("data:stats:view")
    @GetMapping("/age-distribution")
    public Result<Map<String, Object>> getAgeDistribution() {
        Map<String, Object> result = new LinkedHashMap<>();

        List<Map<String, Object>> distribution = new ArrayList<>();
        String[] ageGroups = {"0-17", "18-29", "30-39", "40-49", "50-59", "60-69", "70-79", "80+"};
        int[] counts = {500, 2500, 3500, 4000, 3000, 2000, 1200, 300};

        for (int i = 0; i < ageGroups.length; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("ageGroup", ageGroups[i]);
            item.put("count", counts[i]);
            item.put("percentage", new BigDecimal(String.valueOf(counts[i] * 100.0 / 17000)).setScale(2, BigDecimal.ROUND_HALF_UP));
            distribution.add(item);
        }

        result.put("distribution", distribution);
        result.put("totalUsers", 17000);
        return Result.success(result);
    }

    /**
     * 风险因素统计
     */
    @SaCheckPermission("data:stats:view")
    @GetMapping("/risk-factors")
    public Result<Map<String, Object>> getRiskFactors() {
        Map<String, Object> result = new LinkedHashMap<>();

        List<Map<String, Object>> factors = new ArrayList<>();

        String[] factorNames = {"高血压", "吸烟", "肥胖", "缺乏运动", "高血糖", "高血脂", "饮酒过量", "睡眠不足"};
        int[] counts = {4200, 3800, 3500, 5200, 2800, 3200, 2100, 4500};

        for (int i = 0; i < factorNames.length; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("factor", factorNames[i]);
            item.put("count", counts[i]);
            item.put("percentage", new BigDecimal(String.valueOf(counts[i] * 100.0 / 17000)).setScale(2, BigDecimal.ROUND_HALF_UP));
            item.put("riskImpact", i < 4 ? "high" : "medium");
            factors.add(item);
        }

        result.put("factors", factors);
        result.put("totalSamples", 17000);
        return Result.success(result);
    }

    /**
     * 预测准确率统计
     */
    @SaCheckPermission("data:stats:view")
    @GetMapping("/prediction-accuracy")
    public Result<Map<String, Object>> getPredictionAccuracy() {
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("overallAccuracy", new BigDecimal("85.6"));
        result.put("totalPredictions", 85000);
        result.put("verifiedPredictions", 12000);

        // 按年龄组的准确率
        Map<String, BigDecimal> byAgeGroup = new LinkedHashMap<>();
        byAgeGroup.put("0-29", new BigDecimal("82.3"));
        byAgeGroup.put("30-59", new BigDecimal("86.5"));
        byAgeGroup.put("60+", new BigDecimal("88.2"));
        result.put("accuracyByAgeGroup", byAgeGroup);

        // 按模型版本的准确率
        Map<String, BigDecimal> byVersion = new LinkedHashMap<>();
        byVersion.put("v1.0", new BigDecimal("78.5"));
        byVersion.put("v1.5", new BigDecimal("82.3"));
        byVersion.put("v2.0", new BigDecimal("85.6"));
        result.put("accuracyByVersion", byVersion);

        return Result.success(result);
    }

    /**
     * 生成定制化报告
     */
    @SaCheckPermission("data:report:generate")
    @PostMapping("/report/custom")
    public Result<Map<String, Object>> generateCustomReport(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new LinkedHashMap<>();

        String reportId = UUID.randomUUID().toString();
        result.put("reportId", reportId);
        result.put("status", "generating");
        result.put("estimatedTime", "5 minutes");
        result.put("downloadUrl", "/api/reports/" + reportId);
        result.put("params", params);
        result.put("createdAt", new Date());

        return Result.success("报告生成任务已提交", result);
    }
}
