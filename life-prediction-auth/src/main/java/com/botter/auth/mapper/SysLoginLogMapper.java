package com.botter.auth.mapper;

import com.botter.auth.entity.SysLoginLogEntity;
import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志表 Mapper
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLogEntity> {
}
