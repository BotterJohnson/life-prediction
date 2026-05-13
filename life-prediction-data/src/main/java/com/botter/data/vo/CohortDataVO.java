package com.botter.data.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 队列研究数据VO
 *
 * @author Botter
 */
@Data
public class CohortDataVO {

    /** 队列样本数 */
    private Integer sampleSize;

    /** 筛选条件 */
    private Map<String, Object> filterCriteria;

    /** 年龄范围 */
    private String ageRange;

    /** 平均年龄 */
    private BigDecimal avgAge;

    /** 性别分布 */
    private Map<String, Long> genderDistribution;

    /** 平均预期寿命 */
    private BigDecimal avgLifeExpectancy;

    /** 平均健康评分 */
    private BigDecimal avgHealthScore;

    /** 风险因素统计 */
    private List<Map<String, Object>> riskFactorStats;

    /** 脱敏样本数据（仅统计特征，不含个人信息） */
    private List<Map<String, Object>> anonymizedSamples;
}
