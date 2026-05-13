package com.botter.data.service;

import com.botter.data.vo.AnalysisResultVO;
import com.botter.data.vo.TrendDataVO;
import com.botter.data.vo.CohortDataVO;

import java.util.List;
import java.util.Map;

/**
 * 研究员服务接口
 * 提供公共卫生研究、数据分析相关功能
 *
 * @author Botter
 */
public interface IResearcherService {

    /**
     * 获取脱敏统计分析数据
     */
    AnalysisResultVO getAnalysisData(String ageGroup, String region, Integer year);

    /**
     * 获取健康趋势分析
     */
    List<TrendDataVO> getHealthTrends(String indicator, Integer years);

    /**
     * 导出研究数据（脱敏）
     */
    Map<String, Object> exportResearchData(Map<String, Object> exportParams);

    /**
     * 队列研究数据查询
     */
    CohortDataVO getCohortData(Integer minAge, Integer maxAge, String riskLevel, Integer sampleSize);

    /**
     * 因素相关性分析
     */
    Map<String, Object> getCorrelationAnalysis(List<String> factors);

    /**
     * 获取区域健康对比数据
     */
    Map<String, Object> getRegionComparison(List<String> regions, Integer year);
}
