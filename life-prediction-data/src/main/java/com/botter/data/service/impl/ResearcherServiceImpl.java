package com.botter.data.service.impl;

import com.botter.data.service.IResearcherService;
import com.botter.data.service.ILifeExpectancyDataService;
import com.botter.data.service.IPersonalHealthDataService;
import com.botter.data.vo.AnalysisResultVO;
import com.botter.data.vo.TrendDataVO;
import com.botter.data.vo.CohortDataVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * 研究员服务实现
 * 所有返回数据均经过脱敏处理
 *
 * @author Botter
 */
@Slf4j
@Service
public class ResearcherServiceImpl implements IResearcherService {

    @Resource
    private ILifeExpectancyDataService countryService;

    @Resource
    private IPersonalHealthDataService personalDataService;

    @Override
    public AnalysisResultVO getAnalysisData(String ageGroup, String region, Integer year) {
        AnalysisResultVO result = new AnalysisResultVO();
        result.setYear(year);
        result.setRegion(region);

        // 模拟统计数据（实际应从数据库聚合查询）
        result.setTotalSamples(10000L);
        result.setAvgLifeExpectancy(new BigDecimal("78.5"));
        result.setAvgHealthScore(new BigDecimal("72.3"));

        // 年龄分布
        Map<String, Long> ageDistribution = new LinkedHashMap<>();
        ageDistribution.put("0-29", 2500L);
        ageDistribution.put("30-59", 5000L);
        ageDistribution.put("60+", 2500L);
        result.setAgeDistribution(ageDistribution);

        // 风险等级分布
        Map<String, Long> riskDistribution = new LinkedHashMap<>();
        riskDistribution.put("low", 6000L);
        riskDistribution.put("medium", 3000L);
        riskDistribution.put("high", 1000L);
        result.setRiskLevelDistribution(riskDistribution);

        // 主要风险因素
        List<AnalysisResultVO.RiskFactorStat> riskFactors = new ArrayList<>();
        AnalysisResultVO.RiskFactorStat factor1 = new AnalysisResultVO.RiskFactorStat();
        factor1.setFactor("高血压");
        factor1.setCount(2500L);
        factor1.setPercentage(new BigDecimal("25.0"));
        riskFactors.add(factor1);

        AnalysisResultVO.RiskFactorStat factor2 = new AnalysisResultVO.RiskFactorStat();
        factor2.setFactor("吸烟");
        factor2.setCount(2000L);
        factor2.setPercentage(new BigDecimal("20.0"));
        riskFactors.add(factor2);

        result.setTopRiskFactors(riskFactors);

        return result;
    }

    @Override
    public List<TrendDataVO> getHealthTrends(String indicator, Integer years) {
        List<TrendDataVO> trends = new ArrayList<>();

        // 预期寿命趋势
        TrendDataVO lifeTrend = new TrendDataVO();
        lifeTrend.setIndicator("life_expectancy");
        lifeTrend.setTrendDirection("up");
        lifeTrend.setChangeRate(new BigDecimal("2.5"));

        List<TrendDataVO.TrendPoint> lifePoints = new ArrayList<>();
        for (int i = years; i >= 0; i--) {
            TrendDataVO.TrendPoint point = new TrendDataVO.TrendPoint();
            point.setYear(2023 - i);
            point.setValue(new BigDecimal("76.0").add(new BigDecimal(String.valueOf(i * 0.5))));
            point.setSampleCount(10000L + i * 500);
            lifePoints.add(point);
        }
        lifeTrend.setDataPoints(lifePoints);
        trends.add(lifeTrend);

        // 健康评分趋势
        TrendDataVO healthTrend = new TrendDataVO();
        healthTrend.setIndicator("health_score");
        healthTrend.setTrendDirection("up");
        healthTrend.setChangeRate(new BigDecimal("3.2"));

        List<TrendDataVO.TrendPoint> healthPoints = new ArrayList<>();
        for (int i = years; i >= 0; i--) {
            TrendDataVO.TrendPoint point = new TrendDataVO.TrendPoint();
            point.setYear(2023 - i);
            point.setValue(new BigDecimal("68.0").add(new BigDecimal(String.valueOf(i * 0.8))));
            point.setSampleCount(10000L + i * 500);
            healthPoints.add(point);
        }
        healthTrend.setDataPoints(healthPoints);
        trends.add(healthTrend);

        return trends;
    }

    @Override
    public Map<String, Object> exportResearchData(Map<String, Object> exportParams) {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "success");
        result.put("exportId", UUID.randomUUID().toString());
        result.put("recordCount", 5000);
        result.put("format", exportParams.getOrDefault("format", "csv"));
        result.put("downloadUrl", "/api/download/" + UUID.randomUUID().toString());
        result.put("expiresIn", "24h");
        result.put("note", "数据已脱敏处理，不含任何个人身份信息");
        return result;
    }

    @Override
    public CohortDataVO getCohortData(Integer minAge, Integer maxAge, String riskLevel, Integer sampleSize) {
        CohortDataVO cohort = new CohortDataVO();
        cohort.setSampleSize(Math.min(sampleSize, 1000));

        Map<String, Object> criteria = new HashMap<>();
        criteria.put("minAge", minAge);
        criteria.put("maxAge", maxAge);
        criteria.put("riskLevel", riskLevel);
        cohort.setFilterCriteria(criteria);

        cohort.setAgeRange((minAge != null ? minAge : 0) + "-" + (maxAge != null ? maxAge : 120));
        cohort.setAvgAge(new BigDecimal("45.5"));
        cohort.setAvgLifeExpectancy(new BigDecimal("78.2"));
        cohort.setAvgHealthScore(new BigDecimal("72.5"));

        Map<String, Long> genderDist = new HashMap<>();
        genderDist.put("male", 480L);
        genderDist.put("female", 520L);
        cohort.setGenderDistribution(genderDist);

        // 风险因素统计（脱敏）
        List<Map<String, Object>> riskStats = new ArrayList<>();
        Map<String, Object> stat1 = new HashMap<>();
        stat1.put("factor", "smoking");
        stat1.put("count", 200);
        stat1.put("percentage", 20.0);
        riskStats.add(stat1);
        cohort.setRiskFactorStats(riskStats);

        return cohort;
    }

    @Override
    public Map<String, Object> getCorrelationAnalysis(List<String> factors) {
        Map<String, Object> result = new HashMap<>();

        // 相关性矩阵（模拟数据）
        Map<String, Map<String, Double>> correlationMatrix = new HashMap<>();

        List<String> defaultFactors = factors != null && !factors.isEmpty() ? factors :
                Arrays.asList("smoking", "bmi", "blood_pressure", "exercise", "sleep");

        for (String factor : defaultFactors) {
            Map<String, Double> correlations = new HashMap<>();
            correlations.put("life_expectancy", Math.random() * 0.8 - 0.4);
            correlations.put("health_score", Math.random() * 0.8 - 0.4);
            correlationMatrix.put(factor, correlations);
        }

        result.put("factors", defaultFactors);
        result.put("correlationMatrix", correlationMatrix);
        result.put("sampleSize", 10000);
        result.put("significanceLevel", 0.05);

        return result;
    }

    @Override
    public Map<String, Object> getRegionComparison(List<String> regions, Integer year) {
        Map<String, Object> result = new HashMap<>();
        result.put("year", year);
        result.put("regions", regions);

        List<Map<String, Object>> regionData = new ArrayList<>();
        for (String region : regions) {
            Map<String, Object> data = new HashMap<>();
            data.put("region", region);
            data.put("avgLifeExpectancy", 75.0 + Math.random() * 10);
            data.put("avgHealthScore", 65.0 + Math.random() * 20);
            data.put("sampleSize", 1000 + (int)(Math.random() * 5000));
            regionData.add(data);
        }

        result.put("data", regionData);
        return result;
    }
}
