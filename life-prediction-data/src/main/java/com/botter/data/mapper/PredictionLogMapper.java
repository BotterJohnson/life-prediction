package com.botter.data.mapper;

import com.mybatisflex.core.BaseMapper;
import com.botter.data.entity.PredictionLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 预测记录 Mapper
 *
 * @author Botter
 */
@Mapper
public interface PredictionLogMapper extends BaseMapper<PredictionLogEntity> {
}
