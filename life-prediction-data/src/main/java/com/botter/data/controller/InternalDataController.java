package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaIgnore;

import com.botter.common.entity.Result;
import com.botter.data.entity.HealthCheckupReportEntity;
import com.botter.data.entity.HealthPlanEntity;
import com.botter.data.entity.PersonalHealthDataEntity;
import com.botter.data.entity.PredictionLogEntity;
import com.botter.data.service.IHealthCheckupReportService;
import com.botter.data.service.IHealthPlanService;
import com.botter.data.service.IPersonalHealthDataService;
import com.botter.data.service.IPredictionLogService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 内部服务接口 - 供 agent 模块调用，不经过 sa-token 权限校验
 * 仅限内网调用，网关层需屏蔽外部访问 /internal/** 路径
 */
@SaIgnore
@Slf4j
@RestController
@RequestMapping("/internal")
public class InternalDataController {

    @Resource
    private IPersonalHealthDataService personalHealthDataService;

    @Resource
    private IHealthCheckupReportService healthCheckupReportService;

    @Resource
    private IPredictionLogService predictionLogService;

    /** 获取用户最新健康数据 */
    @GetMapping("/personal/latest")
    public Result<PersonalHealthDataEntity> getLatestPersonal(@RequestParam Long userId) {
        return Result.success(personalHealthDataService.getLatestByUserId(userId));
    }

    /** 获取用户最近N条健康数据 */
    @GetMapping("/personal/trend")
    public Result<List<PersonalHealthDataEntity>> getPersonalTrend(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "30") Integer days) {
        return Result.success(personalHealthDataService.getHealthTrend(userId, days));
    }

    /** 获取用户最新体检报告 */
    @GetMapping("/checkup/latest")
    public Result<HealthCheckupReportEntity> getLatestCheckup(@RequestParam Long userId) {
        return Result.success(healthCheckupReportService.getLatestByUserId(userId));
    }

    @Resource
    private IHealthPlanService healthPlanService;

    /** 获取用户最新预测记录 */
    @GetMapping("/prediction/latest")
    public Result<PredictionLogEntity> getLatestPrediction(@RequestParam Long userId) {
        return Result.success(predictionLogService.getLatestByUserId(userId));
    }

    /** 获取用户健康计划列表 */
    @GetMapping("/plan/list")
    public Result<List<HealthPlanEntity>> getHealthPlans(@RequestParam Long userId) {
        return Result.success(healthPlanService.getAllPlans(userId));
    }

    /** 获取用户预测历史 */
    @GetMapping("/prediction/history")
    public Result<List<PredictionLogEntity>> getPredictionHistory(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "5") Integer limit) {
        return Result.success(predictionLogService.getHistoryByUserId(userId, limit));
    }
}
