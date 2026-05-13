package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.botter.common.entity.Result;
import com.botter.data.entity.HealthCheckupReportEntity;
import com.botter.data.service.IHealthCheckupReportService;
import com.mybatisflex.core.paginate.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

/**
 * 体检报告控制器
 * 提供体检报告的上传、查询与管理
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/checkup")
public class HealthCheckupReportController {

    @Resource
    private IHealthCheckupReportService healthCheckupReportService;

    /**
     * 分页查询当前用户的体检报告
     */
    @SaCheckPermission("data:checkup:view:self")
    @GetMapping("/page")
    public Result<Page<HealthCheckupReportEntity>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = StpUtil.getLoginIdAsLong();
        Page<HealthCheckupReportEntity> page = healthCheckupReportService.pageByUserId(userId, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 获取当前用户最新的体检报告
     */
    @SaCheckPermission("data:checkup:view:self")
    @GetMapping("/latest")
    public Result<HealthCheckupReportEntity> getLatest() {
        Long userId = StpUtil.getLoginIdAsLong();
        HealthCheckupReportEntity entity = healthCheckupReportService.getLatestByUserId(userId);
        return Result.success(entity);
    }

    /**
     * 获取当前用户所有体检报告列表
     */
    @SaCheckPermission("data:checkup:view:self")
    @GetMapping("/list")
    public Result<List<HealthCheckupReportEntity>> list() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<HealthCheckupReportEntity> list = healthCheckupReportService.listByUserId(userId);
        return Result.success(list);
    }

    /**
     * 上传/录入体检报告
     */
    @SaCheckPermission("data:checkup:upload:self")
    @PostMapping("/save")
    public Result<Boolean> save(@RequestBody HealthCheckupReportEntity entity) {
        Long userId = StpUtil.getLoginIdAsLong();
        entity.setUserId(userId);
        entity.setCreateTime(new Date());
        entity.setUpdateTime(new Date());
        entity.setDeleted(0);
        boolean result = healthCheckupReportService.save(entity);
        return result ? Result.success(true) : Result.fail("保存失败");
    }

    /**
     * 更新体检报告
     */
    @SaCheckPermission("data:checkup:upload:self")
    @PutMapping("/update")
    public Result<Boolean> update(@RequestBody HealthCheckupReportEntity entity) {
        Long userId = StpUtil.getLoginIdAsLong();
        // 验证数据归属
        HealthCheckupReportEntity existing = healthCheckupReportService.getById(entity.getId());
        if (existing == null || !existing.getUserId().equals(userId)) {
            return Result.fail("无权修改此报告");
        }
        entity.setUserId(userId);
        entity.setUpdateTime(new Date());
        boolean result = healthCheckupReportService.updateById(entity);
        return result ? Result.success(true) : Result.fail("更新失败");
    }

    /**
     * 删除体检报告（逻辑删除）
     */
    @SaCheckPermission("data:checkup:upload:self")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        // 验证数据归属
        HealthCheckupReportEntity existing = healthCheckupReportService.getById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return Result.fail("无权删除此报告");
        }
        existing.setDeleted(1);
        existing.setUpdateTime(new Date());
        boolean result = healthCheckupReportService.updateById(existing);
        return result ? Result.success(true) : Result.fail("删除失败");
    }

    /**
     * 根据ID获取详情
     */
    @SaCheckPermission("data:checkup:view:self")
    @GetMapping("/{id}")
    public Result<HealthCheckupReportEntity> getById(@PathVariable Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        HealthCheckupReportEntity entity = healthCheckupReportService.getById(id);
        if (entity == null || !entity.getUserId().equals(userId)) {
            return Result.fail("报告不存在或无权访问");
        }
        return Result.success(entity);
    }

    // ==================== 管理员接口 ====================

    /**
     * 管理员分页查询所有体检报告
     */
    @SaCheckPermission("data:checkup:view:all")
    @GetMapping("/admin/page")
    public Result<Page<HealthCheckupReportEntity>> adminPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String riskLevel) {
        Page<HealthCheckupReportEntity> page = healthCheckupReportService.pageAll(pageNum, pageSize, userId, riskLevel);
        return Result.success(page);
    }

    /**
     * 管理员查看任意用户体检报告详情
     */
    @SaCheckPermission("data:checkup:view:all")
    @GetMapping("/admin/{id}")
    public Result<HealthCheckupReportEntity> adminGetById(@PathVariable Long id) {
        HealthCheckupReportEntity entity = healthCheckupReportService.getById(id);
        if (entity == null) {
            return Result.fail("报告不存在");
        }
        return Result.success(entity);
    }
}
