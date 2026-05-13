package com.botter.data.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 统计分析结果VO
 *
 * @author Botter
 */
@Data
public class AnalysisResultVO {

    /** 样本总数 */
    private Long totalSamples;

    /** 年龄分布 */
    private Map<String, Long> ageDistribution;

    /** 平均预期寿命 */
    private BigDecimal avgLifeExpectancy;

    /** 平均健康评分 */
    private BigDecimal avgHealthScore;

    /** 风险等级分布 */
    private Map<String, Long> riskLevelDistribution;

    /** 主要风险因素 */
    private List<RiskFactorStat> topRiskFactors;

    /** 统计年份 */
    private Integer year;

    /** 统计区域 */
    private String region;

    @Data
    public static class RiskFactorStat {
        private String factor;
        private Long count;
        private BigDecimal percentage;
    }
}
