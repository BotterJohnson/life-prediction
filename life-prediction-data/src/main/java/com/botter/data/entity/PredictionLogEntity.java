package com.botter.data.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 预测记录实体
 * 对应 prediction_log 表
 *
 * @author Botter
 */
@Data
@Table("prediction_log")
public class PredictionLogEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 年龄
     */
    private Integer age;

    /**
     * 年龄组 (0-29, 30-59, 60+)
     */
    private String ageGroup;

    /**
     * 输入参数 (JSON)
     */
    private String inputData;

    /**
     * 预测寿命
     */
    private BigDecimal predictedLifespan;

    /**
     * 置信度
     */
    private BigDecimal confidence;

    /**
     * 风险等级
     */
    private String riskLevel;

    /**
     * 健康评分
     */
    private Integer healthScore;

    /**
     * 风险因素 (JSON数组)
     */
    private String riskFactors;

    /**
     * 健康建议 (JSON数组)
     */
    private String suggestions;

    /**
     * 模型版本
     */
    private String modelVersion;

    /**
     * 参数完整度
     */
    private String paramsCompleteness;

    /**
     * 创建时间
     */
    private Date createdAt;
}
