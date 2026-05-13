package com.botter.data.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 趋势数据VO
 *
 * @author Botter
 */
@Data
public class TrendDataVO {

    /** 指标名称 */
    private String indicator;

    /** 趋势数据点 */
    private List<TrendPoint> dataPoints;

    /** 变化率 */
    private BigDecimal changeRate;

    /** 趋势方向: up/down/stable */
    private String trendDirection;

    @Data
    public static class TrendPoint {
        private Integer year;
        private BigDecimal value;
        private Long sampleCount;
    }
}
