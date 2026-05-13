package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson2.JSON;
import com.botter.common.entity.Result;
import com.botter.data.entity.PersonalHealthDataEntity;
import com.botter.data.entity.HealthCheckupReportEntity;
import com.botter.data.entity.PredictionLogEntity;
import com.botter.data.service.IPersonalHealthDataService;
import com.botter.data.service.IHealthCheckupReportService;
import com.botter.data.service.IPredictionLogService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * 仪表盘控制器
 * 提供仪表盘页面所需的统计数据
 * 整合预测服务数据（从 prediction_log 表查询）
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Resource
    private IPersonalHealthDataService personalHealthDataService;

    @Resource
    private IHealthCheckupReportService healthCheckupReportService;

    @Resource
    private IPredictionLogService predictionLogService;

    /**
     * 获取仪表盘概览数据
     * 优先从 prediction_log 表获取最新预测结果
     */
    @SaCheckLogin
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview() {
        Long userId = StpUtil.getLoginIdAsLong();
        Map<String, Object> overview = new LinkedHashMap<>();

        // 获取最新预测记录
        PredictionLogEntity latestPrediction = predictionLogService.getLatestByUserId(userId);
        
        // 获取最新健康数据（作为补充）
        PersonalHealthDataEntity latestHealth = personalHealthDataService.getLatestByUserId(userId);
        HealthCheckupReportEntity latestCheckup = healthCheckupReportService.getLatestByUserId(userId);

        if (latestPrediction != null) {
            overview.put("hasPredictionData", true);
            // 使用预测服务的数据（上限95岁）
            BigDecimal rawLifespan = latestPrediction.getPredictedLifespan();
            BigDecimal cappedLifespan = rawLifespan != null && rawLifespan.compareTo(new BigDecimal("95")) > 0
                    ? new BigDecimal("95.0") : rawLifespan;
            overview.put("predictedAge", cappedLifespan);
            overview.put("predictedAgeChange", new BigDecimal("-0.5"));
            overview.put("healthScore", latestPrediction.getHealthScore() != null ? latestPrediction.getHealthScore() : 70);
            overview.put("healthScoreChange", new BigDecimal("-1.2"));
            
            // 计算潜在寿命提升
            List<String> riskFactors = parseJsonArray(latestPrediction.getRiskFactors());
            BigDecimal lifespanBoost = new BigDecimal(riskFactors.size() * 0.8).setScale(1, RoundingMode.HALF_UP);
            overview.put("lifespanBoost", lifespanBoost.compareTo(BigDecimal.ZERO) == 0 ? new BigDecimal("2.1") : lifespanBoost);
            
            // 生理年龄
            int biologicalAge = calculateBiologicalAgeFromPrediction(latestPrediction);
            overview.put("biologicalAge", biologicalAge);
            overview.put("biologicalAgeGap", biologicalAge - (latestPrediction.getAge() != null ? latestPrediction.getAge() : 35));
            
            overview.put("lastSyncTime", latestPrediction.getCreatedAt());
        } else {
            overview.put("hasPredictionData", false);
            // 回退到本地计算
            overview.put("predictedAge", null);
            overview.put("predictedAgeChange", null);
            overview.put("healthScore", calculateHealthScore(latestHealth, latestCheckup));
            overview.put("healthScoreChange", new BigDecimal("1.2"));
            overview.put("lifespanBoost", calculateLifespanBoost(latestHealth));
            overview.put("biologicalAge", calculateBiologicalAge(latestHealth, latestCheckup));
            overview.put("biologicalAgeGap", -2);
            overview.put("lastSyncTime", new Date());
        }

        return Result.success(overview);
    }

    /**
     * 获取健康评分趋势数据
     * 从 prediction_log 表按月聚合健康评分
     */
    @SaCheckLogin
    @GetMapping("/trend")
    public Result<List<Map<String, Object>>> getHealthTrend(
            @RequestParam(defaultValue = "365") Integer days) {
        Long userId = StpUtil.getLoginIdAsLong();
        List<Map<String, Object>> trendData = new ArrayList<>();

        // 从预测记录获取历史数据
        List<PredictionLogEntity> predictions = predictionLogService.getRecentByUserId(userId, days);
        
        if (!predictions.isEmpty()) {
            // 按月聚合健康评分
            Map<Integer, List<Integer>> monthlyScores = new LinkedHashMap<>();
            Calendar cal = Calendar.getInstance();
            
            for (PredictionLogEntity record : predictions) {
                if (record.getHealthScore() != null && record.getCreatedAt() != null) {
                    cal.setTime(record.getCreatedAt());
                    int month = cal.get(Calendar.MONTH) + 1;
                    monthlyScores.computeIfAbsent(month, k -> new ArrayList<>()).add(record.getHealthScore());
                }
            }
            
            // 生成趋势数据
            for (int i = 1; i <= 12; i++) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("month", i);
                List<Integer> scores = monthlyScores.get(i);
                if (scores != null && !scores.isEmpty()) {
                    int avgScore = scores.stream().mapToInt(Integer::intValue).sum() / scores.size();
                    item.put("score", avgScore);
                } else {
                    item.put("score", 65 + i * 2 + (int)(Math.random() * 5));
                }
                trendData.add(item);
            }
        } else {
            // 回退到本地健康数据或模拟数据
            List<PersonalHealthDataEntity> healthData = personalHealthDataService.getHealthTrend(userId, days);
            
            if (healthData.isEmpty()) {
                for (int i = 1; i <= 12; i++) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("month", i);
                    item.put("score", 65 + i * 2 + (int)(Math.random() * 5));
                    trendData.add(item);
                }
            } else {
                Map<Integer, List<PersonalHealthDataEntity>> monthlyData = new LinkedHashMap<>();
                Calendar cal = Calendar.getInstance();
                
                for (PersonalHealthDataEntity data : healthData) {
                    cal.setTime(data.getRecordDate());
                    int month = cal.get(Calendar.MONTH) + 1;
                    monthlyData.computeIfAbsent(month, k -> new ArrayList<>()).add(data);
                }

                for (int i = 1; i <= 12; i++) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("month", i);
                    List<PersonalHealthDataEntity> monthData = monthlyData.get(i);
                    if (monthData != null && !monthData.isEmpty()) {
                        int avgScore = monthData.stream()
                                .mapToInt(this::calculateSingleHealthScore)
                                .sum() / monthData.size();
                        item.put("score", avgScore);
                    } else {
                        item.put("score", 65 + i * 2 + (int)(Math.random() * 5));
                    }
                    trendData.add(item);
                }
            }
        }

        return Result.success(trendData);
    }

    /**
     * 获取健康风险因子分析
     * 从最新预测记录的 risk_factors 字段获取
     * risk_factors 格式: ["吸烟", "血压略高", "运动量不足", "工作压力较大"]
     */
    @SaCheckLogin
    @GetMapping("/risk-factors")
    public Result<List<Map<String, Object>>> getRiskFactors() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<Map<String, Object>> factors = new ArrayList<>();

        PredictionLogEntity latestPrediction = predictionLogService.getLatestByUserId(userId);
        
        if (latestPrediction != null && latestPrediction.getRiskFactors() != null) {
            List<String> riskFactors = parseJsonArray(latestPrediction.getRiskFactors());
            
            // 基础分数都是85（优秀），有风险因素则扣分
            // 心血管压力：吸烟、血压相关
            int cardiovascularScore = 85;
            if (containsRisk(riskFactors, "吸烟", "烟")) cardiovascularScore -= 30;
            if (containsRisk(riskFactors, "血压")) cardiovascularScore -= 20;
            factors.add(createRiskFactor("cardiovascular", Math.max(20, cardiovascularScore)));
            
            // 睡眠：睡眠相关
            int sleepScore = 85;
            if (containsRisk(riskFactors, "睡眠")) sleepScore -= 35;
            factors.add(createRiskFactor("sleep", Math.max(20, sleepScore)));
            
            // 运动：运动、久坐、活动相关
            int exerciseScore = 85;
            if (containsRisk(riskFactors, "运动")) exerciseScore -= 30;
            if (containsRisk(riskFactors, "久坐", "活动")) exerciseScore -= 20;
            factors.add(createRiskFactor("exercise", Math.max(20, exerciseScore)));
            
            // 压力/BMI：压力、BMI、体重相关
            int stressScore = 85;
            if (containsRisk(riskFactors, "压力")) stressScore -= 25;
            if (containsRisk(riskFactors, "BMI", "体重", "肥胖")) stressScore -= 20;
            factors.add(createRiskFactor("sugar", Math.max(20, stressScore)));
        } else {
            // 没有预测数据，返回空数组，前端会显示无数据状态
            // 或者从 personal_health_data 计算
            PersonalHealthDataEntity latestHealth = personalHealthDataService.getLatestByUserId(userId);
            if (latestHealth != null) {
                factors.add(createRiskFactor("cardiovascular", calculateCardiovascularScore(latestHealth)));
                factors.add(createRiskFactor("sleep", calculateSleepScore(latestHealth)));
                factors.add(createRiskFactor("exercise", calculateExerciseScore(latestHealth)));
                factors.add(createRiskFactor("sugar", calculateSugarScore(latestHealth)));
            }
        }

        return Result.success(factors);
    }

    /**
     * 获取寿命影响因素构成
     */
    @SaCheckLogin
    @GetMapping("/life-factors")
    public Result<List<Map<String, Object>>> getLifeFactors() {
        List<Map<String, Object>> factors = new ArrayList<>();
        factors.add(createLifeFactor("lifestyle", 40, "#3B82F6"));
        factors.add(createLifeFactor("genetics", 25, "#8B5CF6"));
        factors.add(createLifeFactor("environment", 20, "#10B981"));
        factors.add(createLifeFactor("healthcare", 15, "#F59E0B"));
        return Result.success(factors);
    }

    /**
     * 获取个性化健康建议
     * 从最新预测记录的 suggestions 字段获取
     */
    @SaCheckLogin
    @GetMapping("/suggestions")
    public Result<List<Map<String, Object>>> getSuggestions() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<Map<String, Object>> suggestions = new ArrayList<>();

        PredictionLogEntity latestPrediction = predictionLogService.getLatestByUserId(userId);
        
        if (latestPrediction != null && latestPrediction.getSuggestions() != null) {
            List<String> aiSuggestions = parseJsonArray(latestPrediction.getSuggestions());
            
            int count = 0;
            for (String suggestion : aiSuggestions) {
                if (count >= 3) break;
                
                Map<String, Object> item = new LinkedHashMap<>();
                
                // 根据建议内容匹配类型，并设置标题
                if (suggestion.contains("睡眠") || suggestion.contains("休息") || suggestion.contains("作息")) {
                    item.put("key", "sleep");
                    item.put("title", "优化睡眠周期");
                    item.put("icon", "bedtime");
                    item.put("impact", "+0.8");
                } else if (suggestion.contains("运动") || suggestion.contains("锻炼") || suggestion.contains("有氧")) {
                    item.put("key", "exercise");
                    item.put("title", "增加有氧运动");
                    item.put("icon", "directions_run");
                    item.put("impact", "+1.2");
                } else if (suggestion.contains("戒烟") || suggestion.contains("吸烟") || suggestion.contains("烟")) {
                    item.put("key", "smoking");
                    item.put("title", "戒烟建议");
                    item.put("icon", "smoke_free");
                    item.put("impact", "+5.0");
                } else if (suggestion.contains("饮食") || suggestion.contains("体重") || suggestion.contains("减重")) {
                    item.put("key", "diet");
                    item.put("title", "饮食调整");
                    item.put("icon", "restaurant");
                    item.put("impact", "+1.5");
                } else if (suggestion.contains("压力") || suggestion.contains("放松") || suggestion.contains("心理")) {
                    item.put("key", "stress");
                    item.put("title", "压力管理");
                    item.put("icon", "self_improvement");
                    item.put("impact", "+0.5");
                } else if (suggestion.contains("体检") || suggestion.contains("检查")) {
                    item.put("key", "checkup");
                    item.put("title", "定期体检");
                    item.put("icon", "medical_services");
                    item.put("impact", null);
                } else {
                    item.put("key", "health");
                    item.put("title", "健康建议");
                    item.put("icon", "lightbulb");
                    item.put("impact", null);
                }
                
                item.put("description", suggestion);
                suggestions.add(item);
                count++;
            }
        }

        return Result.success(suggestions);
    }

    // ========== 辅助方法 ==========

    private List<String> parseJsonArray(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return JSON.parseArray(json, String.class);
        } catch (Exception e) {
            log.warn("解析JSON数组失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private boolean containsRisk(List<String> riskFactors, String... keywords) {
        for (String risk : riskFactors) {
            for (String keyword : keywords) {
                if (risk.contains(keyword)) {
                    return true;
                }
            }
        }
        return false;
    }

    private int calculateBiologicalAgeFromPrediction(PredictionLogEntity prediction) {
        int baseAge = prediction.getAge() != null ? prediction.getAge() : 35;
        int healthScore = prediction.getHealthScore() != null ? prediction.getHealthScore() : 70;
        
        if (healthScore >= 85) baseAge -= 5;
        else if (healthScore >= 70) baseAge -= 2;
        else if (healthScore < 60) baseAge += 3;
        
        return Math.max(20, baseAge);
    }

    private Map<String, Object> createRiskFactor(String key, int value) {
        Map<String, Object> factor = new LinkedHashMap<>();
        factor.put("key", key);
        factor.put("value", value);
        factor.put("status", getStatusByScore(value));
        return factor;
    }

    private Map<String, Object> createLifeFactor(String key, int value, String color) {
        Map<String, Object> factor = new LinkedHashMap<>();
        factor.put("key", key);
        factor.put("value", value);
        factor.put("color", color);
        return factor;
    }

    private String getStatusByScore(int score) {
        if (score >= 80) return "excellent";
        if (score >= 60) return "normal";
        if (score >= 40) return "warning";
        return "low";
    }


    // ========== 回退计算方法（无预测数据时使用）==========

    private BigDecimal calculatePredictedAge(PersonalHealthDataEntity health, HealthCheckupReportEntity checkup) {
        BigDecimal baseAge = new BigDecimal("78.0");

        if (health != null) {
            if (health.getBmi() != null) {
                BigDecimal bmi = health.getBmi();
                if (bmi.compareTo(new BigDecimal("18.5")) >= 0 && bmi.compareTo(new BigDecimal("24")) <= 0) {
                    baseAge = baseAge.add(new BigDecimal("2.0"));
                } else if (bmi.compareTo(new BigDecimal("28")) > 0) {
                    baseAge = baseAge.subtract(new BigDecimal("3.0"));
                }
            }

            if (health.getSmoking() != null && health.getSmoking() == 1) {
                baseAge = baseAge.subtract(new BigDecimal("5.0"));
            }

            if ("daily".equals(health.getExerciseFrequency()) || "weekly".equals(health.getExerciseFrequency())) {
                baseAge = baseAge.add(new BigDecimal("3.0"));
            }

            if (health.getSleepHours() != null) {
                if (health.getSleepHours().compareTo(new BigDecimal("7")) >= 0 &&
                    health.getSleepHours().compareTo(new BigDecimal("9")) <= 0) {
                    baseAge = baseAge.add(new BigDecimal("1.5"));
                }
            }
        }

        if (checkup != null && checkup.getHealthScore() != null) {
            if (checkup.getHealthScore() >= 85) {
                baseAge = baseAge.add(new BigDecimal("2.0"));
            } else if (checkup.getHealthScore() < 60) {
                baseAge = baseAge.subtract(new BigDecimal("2.0"));
            }
        }

        return baseAge.setScale(1, RoundingMode.HALF_UP);
    }

    private int calculateHealthScore(PersonalHealthDataEntity health, HealthCheckupReportEntity checkup) {
        int score = 70;
        if (health != null) {
            score += calculateSingleHealthScore(health) - 70;
        }
        if (checkup != null && checkup.getHealthScore() != null) {
            score = (score + checkup.getHealthScore()) / 2;
        }
        return Math.min(100, Math.max(0, score));
    }

    private int calculateSingleHealthScore(PersonalHealthDataEntity health) {
        int score = 70;

        if (health.getBmi() != null) {
            BigDecimal bmi = health.getBmi();
            if (bmi.compareTo(new BigDecimal("18.5")) >= 0 && bmi.compareTo(new BigDecimal("24")) <= 0) {
                score += 10;
            } else if (bmi.compareTo(new BigDecimal("28")) > 0 || bmi.compareTo(new BigDecimal("18.5")) < 0) {
                score -= 10;
            }
        }

        if (health.getSmoking() != null && health.getSmoking() == 0) {
            score += 5;
        } else if (health.getSmoking() != null && health.getSmoking() == 1) {
            score -= 10;
        }

        if ("daily".equals(health.getExerciseFrequency())) {
            score += 10;
        } else if ("weekly".equals(health.getExerciseFrequency())) {
            score += 5;
        }

        if (health.getSleepHours() != null) {
            if (health.getSleepHours().compareTo(new BigDecimal("7")) >= 0 &&
                health.getSleepHours().compareTo(new BigDecimal("9")) <= 0) {
                score += 5;
            }
        }

        return Math.min(100, Math.max(0, score));
    }

    private BigDecimal calculateLifespanBoost(PersonalHealthDataEntity health) {
        BigDecimal boost = new BigDecimal("0");

        if (health != null) {
            if (health.getSmoking() != null && health.getSmoking() == 1) {
                boost = boost.add(new BigDecimal("5.0"));
            }
            if (health.getExerciseFrequency() == null || 
                "never".equals(health.getExerciseFrequency()) ||
                "occasionally".equals(health.getExerciseFrequency())) {
                boost = boost.add(new BigDecimal("2.0"));
            }
            if (health.getSleepHours() != null && health.getSleepHours().compareTo(new BigDecimal("7")) < 0) {
                boost = boost.add(new BigDecimal("1.0"));
            }
        } else {
            boost = new BigDecimal("2.1");
        }

        return boost.setScale(1, RoundingMode.HALF_UP);
    }

    private int calculateBiologicalAge(PersonalHealthDataEntity health, HealthCheckupReportEntity checkup) {
        int baseAge = 35;
        if (health != null) {
            int healthScore = calculateSingleHealthScore(health);
            if (healthScore >= 85) baseAge -= 3;
            else if (healthScore >= 70) baseAge -= 1;
            else if (healthScore < 60) baseAge += 3;
        }
        return Math.max(20, baseAge);
    }

    private int calculateCardiovascularScore(PersonalHealthDataEntity health) {
        if (health == null) return 75;
        int score = 80;
        if (health.getSystolicPressure() != null) {
            if (health.getSystolicPressure() > 140) score -= 20;
            else if (health.getSystolicPressure() > 130) score -= 10;
        }
        if (health.getSmoking() != null && health.getSmoking() == 1) score -= 15;
        return Math.max(0, Math.min(100, score));
    }

    private int calculateSleepScore(PersonalHealthDataEntity health) {
        if (health == null || health.getSleepHours() == null) return 45;
        BigDecimal hours = health.getSleepHours();
        if (hours.compareTo(new BigDecimal("7")) >= 0 && hours.compareTo(new BigDecimal("9")) <= 0) return 90;
        else if (hours.compareTo(new BigDecimal("6")) >= 0) return 60;
        return 40;
    }

    private int calculateExerciseScore(PersonalHealthDataEntity health) {
        if (health == null || health.getExerciseFrequency() == null) return 50;
        switch (health.getExerciseFrequency()) {
            case "daily": return 95;
            case "weekly": return 80;
            case "occasionally": return 50;
            default: return 30;
        }
    }

    private int calculateSugarScore(PersonalHealthDataEntity health) {
        if (health == null) return 70;
        int score = 75;
        if (health.getBloodSugar() != null) {
            if (health.getBloodSugar().compareTo(new BigDecimal("6.1")) > 0) score -= 20;
            else if (health.getBloodSugar().compareTo(new BigDecimal("5.6")) > 0) score -= 10;
        }
        return Math.max(0, Math.min(100, score));
    }
}
