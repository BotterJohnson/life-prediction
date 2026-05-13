package com.botter.data.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.botter.common.entity.Result;
import com.botter.data.entity.PersonalHealthDataEntity;
import com.botter.data.service.IPersonalHealthDataService;
import com.mybatisflex.core.paginate.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

/**
 * 个人健康数据控制器
 * 提供个人健康数据的录入、存储与查询
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/personal")
public class PersonalHealthDataController {

    @Resource
    private IPersonalHealthDataService personalHealthDataService;

    /**
     * 分页查询当前用户的健康数据
     */
    @SaCheckPermission("data:personal:view:self")
    @GetMapping("/page")
    public Result<Page<PersonalHealthDataEntity>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = StpUtil.getLoginIdAsLong();
        Page<PersonalHealthDataEntity> page = personalHealthDataService.pageByUserId(userId, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 获取当前用户最新的健康数据
     */
    @SaCheckPermission("data:personal:view:self")
    @GetMapping("/latest")
    public Result<PersonalHealthDataEntity> getLatest() {
        Long userId = StpUtil.getLoginIdAsLong();
        PersonalHealthDataEntity entity = personalHealthDataService.getLatestByUserId(userId);
        return Result.success(entity);
    }

    /**
     * 查询指定日期范围的健康数据
     */
    @SaCheckPermission("data:personal:view:self")
    @GetMapping("/range")
    public Result<List<PersonalHealthDataEntity>> getByDateRange(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate) {
        Long userId = StpUtil.getLoginIdAsLong();
        List<PersonalHealthDataEntity> list = personalHealthDataService.getByDateRange(userId, startDate, endDate);
        return Result.success(list);
    }

    /**
     * 获取健康趋势数据（最近N天）
     */
    @SaCheckPermission("data:personal:view:self")
    @GetMapping("/trend")
    public Result<List<PersonalHealthDataEntity>> getTrend(
            @RequestParam(defaultValue = "30") Integer days) {
        Long userId = StpUtil.getLoginIdAsLong();
        List<PersonalHealthDataEntity> list = personalHealthDataService.getHealthTrend(userId, days);
        return Result.success(list);
    }

    /**
     * 录入健康数据
     */
    @SaCheckPermission("data:personal:edit:self")
    @PostMapping("/save")
    public Result<Boolean> save(@RequestBody PersonalHealthDataEntity entity) {
        Long userId = StpUtil.getLoginIdAsLong();
        entity.setUserId(userId);
        boolean result = personalHealthDataService.saveWithBmi(entity);
        return result ? Result.success(true) : Result.fail("保存失败");
    }

    /**
     * 更新健康数据
     */
    @SaCheckPermission("data:personal:edit:self")
    @PutMapping("/update")
    public Result<Boolean> update(@RequestBody PersonalHealthDataEntity entity) {
        Long userId = StpUtil.getLoginIdAsLong();
        // 验证数据归属
        PersonalHealthDataEntity existing = personalHealthDataService.getById(entity.getId());
        if (existing == null || !existing.getUserId().equals(userId)) {
            return Result.fail("无权修改此数据");
        }
        entity.setUserId(userId);
        entity.setUpdateTime(new Date());
        boolean result = personalHealthDataService.updateById(entity);
        return result ? Result.success(true) : Result.fail("更新失败");
    }

    /**
     * 删除健康数据（逻辑删除）
     */
    @SaCheckPermission("data:personal:delete:self")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        // 验证数据归属
        PersonalHealthDataEntity existing = personalHealthDataService.getById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return Result.fail("无权删除此数据");
        }
        existing.setDeleted(1);
        existing.setUpdateTime(new Date());
        boolean result = personalHealthDataService.updateById(existing);
        return result ? Result.success(true) : Result.fail("删除失败");
    }

    /**
     * 根据ID获取详情
     */
    @SaCheckPermission("data:personal:view:self")
    @GetMapping("/{id}")
    public Result<PersonalHealthDataEntity> getById(@PathVariable Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        PersonalHealthDataEntity entity = personalHealthDataService.getById(id);
        if (entity == null || !entity.getUserId().equals(userId)) {
            return Result.fail("数据不存在或无权访问");
        }
        return Result.success(entity);
    }

    // ==================== 管理员接口 ====================

    /**
     * 管理员分页查询所有用户健康数据
     */
    @SaCheckPermission("data:personal:view:all")
    @GetMapping("/admin/page")
    public Result<Page<PersonalHealthDataEntity>> adminPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate) {
        Page<PersonalHealthDataEntity> page = personalHealthDataService.pageAll(pageNum, pageSize, userId, startDate, endDate);
        return Result.success(page);
    }

    /**
     * 管理员编辑用户健康数据
     */
    @SaCheckPermission("data:personal:edit:all")
    @PutMapping("/admin/update")
    public Result<Boolean> adminUpdate(@RequestBody PersonalHealthDataEntity entity) {
        entity.setUpdateTime(new Date());
        boolean result = personalHealthDataService.updateById(entity);
        return result ? Result.success(true) : Result.fail("更新失败");
    }
}
