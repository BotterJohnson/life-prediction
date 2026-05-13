package com.botter.auth.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.botter.auth.entity.SysOperationLogEntity;
import com.botter.auth.service.ISysOperationLogService;
import com.botter.common.entity.Result;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 操作日志 Controller
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/log/operation")
public class SysOperationLogController {

    @Resource
    private ISysOperationLogService operationLogService;

    /**
     * 获取所有模块列表（用于筛选下拉框）
     */
    @SaCheckPermission("system:log:view")
    @GetMapping("/modules")
    public Result<java.util.List<String>> getModules() {
        try {
            QueryWrapper wrapper = QueryWrapper.create()
                    .select("DISTINCT module")
                    .from(SysOperationLogEntity.class)
                    .where(SysOperationLogEntity::getModule).isNotNull()
                    .and(SysOperationLogEntity::getModule).ne("");
            
            java.util.List<SysOperationLogEntity> list = operationLogService.list(wrapper);
            java.util.List<String> modules = list.stream()
                    .map(SysOperationLogEntity::getModule)
                    .filter(m -> m != null && !m.isEmpty())
                    .distinct()
                    .collect(java.util.stream.Collectors.toList());
            return Result.success(modules);
        } catch (Exception e) {
            log.error("获取模块列表失败", e);
            return Result.fail("获取模块列表失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询操作日志
     */
    @SaCheckPermission("system:log:view")
    @GetMapping("/page")
    public Result<Page<SysOperationLogEntity>> page(
            @RequestParam(defaultValue = "1") Integer pageNumber,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String username) {
        
        try {
            QueryWrapper wrapper = QueryWrapper.create()
                    .from(SysOperationLogEntity.class)
                    .orderBy(SysOperationLogEntity::getCreateTime, false);
            
            if (module != null && !module.isEmpty()) {
                wrapper.and(SysOperationLogEntity::getModule).eq(module);
            }
            if (status != null) {
                wrapper.and(SysOperationLogEntity::getStatus).eq(status);
            }
            if (username != null && !username.isEmpty()) {
                wrapper.and(SysOperationLogEntity::getUsername).like(username);
            }
            
            Page<SysOperationLogEntity> page = operationLogService.page(
                    new Page<>(pageNumber, pageSize), wrapper);
            return Result.success(page);
        } catch (Exception e) {
            log.error("分页查询操作日志失败", e);
            return Result.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 获取日志详情
     */
    @SaCheckPermission("system:log:view")
    @GetMapping("/{id}")
    public Result<SysOperationLogEntity> getById(@PathVariable Long id) {
        SysOperationLogEntity entity = operationLogService.getById(id);
        if (entity == null) {
            return Result.fail("日志不存在");
        }
        return Result.success(entity);
    }

    /**
     * 清空日志（危险操作，仅超级管理员）
     */
    @SaCheckPermission("system:log:delete")
    @DeleteMapping("/clear")
    public Result<Boolean> clear(@RequestParam(required = false) Integer days) {
        // 默认清理30天前的日志
        if (days == null) {
            days = 30;
        }
        // TODO: 实现按天数清理
        return Result.success(true);
    }
}
