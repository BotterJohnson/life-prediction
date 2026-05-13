package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.botter.common.entity.Result;
import com.botter.data.entity.HealthPlanEntity;
import com.botter.data.service.IHealthPlanService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/plan")
public class HealthPlanController {
    @Resource
    private IHealthPlanService healthPlanService;

    @SaCheckLogin
    @GetMapping("/list")
    public Result<List<HealthPlanEntity>> getLists(@RequestParam(required = false, defaultValue = "false") Boolean pendingOnly) {
        Long userId = StpUtil.getLoginIdAsLong();
        if (pendingOnly) {
            return Result.success(healthPlanService.getPendingPlans(userId));
        }
        return Result.success(healthPlanService.getAllPlans(userId));
    }

    @SaCheckLogin
    @PostMapping("/add")
    public Result<Boolean> addPlan(@RequestBody HealthPlanEntity entity) {
        Long userId = StpUtil.getLoginIdAsLong();
        String title = entity.getTitle() == null ? "" : entity.getTitle().trim();
        if (title.isEmpty()) {
            return Result.fail(400, "\u8ba1\u5212\u6807\u9898\u4e0d\u80fd\u4e3a\u7a7a");
        }
        if (healthPlanService.existsByUserIdAndTitle(userId, title)) {
            return Result.fail(409, "\u8be5\u8ba1\u5212\u5df2\u5b58\u5728\uff0c\u4e0d\u80fd\u91cd\u590d\u6dfb\u52a0");
        }

        Date now = new Date();
        entity.setUserId(userId);
        entity.setTitle(title);
        entity.setStatus(0);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        return Result.success(healthPlanService.save(entity));
    }

    @SaCheckLogin
    @PostMapping("/complete/{id}")
    public Result<Boolean> completePlan(@PathVariable Long id) {
        HealthPlanEntity entity = healthPlanService.getById(id);
        if (entity != null && entity.getUserId().equals(StpUtil.getLoginIdAsLong())) {
            entity.setStatus(1);
            entity.setUpdateTime(new Date());
            return Result.success(healthPlanService.updateById(entity));
        }
        return Result.fail("\u672a\u627e\u5230\u8ba1\u5212\u6216\u65e0\u6743\u9650");
    }

    @SaCheckLogin
    @DeleteMapping("/delete/{id}")
    public Result<Boolean> deletePlan(@PathVariable Long id) {
        HealthPlanEntity entity = healthPlanService.getById(id);
        if (entity != null && entity.getUserId().equals(StpUtil.getLoginIdAsLong())) {
            return Result.success(healthPlanService.removeById(id));
        }
        return Result.fail("\u672a\u627e\u5230\u8ba1\u5212\u6216\u65e0\u6743\u9650");
    }
}
