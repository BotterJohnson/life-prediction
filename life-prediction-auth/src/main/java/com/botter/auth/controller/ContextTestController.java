package com.botter.auth.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.botter.auth.context.UserContext;
import com.botter.auth.context.UserContextHolder;
import com.botter.common.entity.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户上下文测试接口（仅用于开发测试，生产环境请删除或禁用）
 *
 * @author Botter
 */
@Slf4j
@RestController
@RequestMapping("/test")
public class ContextTestController {

    /**
     * 获取当前用户上下文完整信息
     * GET /auth/test/context
     */
    @SaCheckLogin
    @GetMapping("/context")
    public Result<UserContext> getContext() {
        UserContext ctx = UserContextHolder.get();
        if (ctx == null) {
            return Result.fail("用户上下文为空");
        }
        log.info("=== 用户上下文测试 ===");
        log.info("用户ID: {}", ctx.getUserId());
        log.info("用户名: {}", ctx.getUsername());
        log.info("昵称: {}", ctx.getNickname());
        log.info("角色: {}", ctx.getRoles());
        log.info("权限: {}", ctx.getPermissions());
        log.info("客户端IP: {}", ctx.getClientIp());
        log.info("浏览器: {}", ctx.getBrowser());
        log.info("操作系统: {}", ctx.getOs());
        log.info("设备类型: {}", ctx.getDeviceType());
        log.info("是否管理员: {}", ctx.isAdmin());
        log.info("=====================");
        return Result.success(ctx);
    }

    /**
     * 快捷方法测试
     * GET /auth/test/quick
     */
    @SaCheckLogin
    @GetMapping("/quick")
    public Result<Map<String, Object>> quickTest() {
        Map<String, Object> result = new HashMap<>();
        
        result.put("userId", UserContextHolder.getUserId());
        result.put("username", UserContextHolder.getUsername());
        result.put("nickname", UserContextHolder.getNickname());
        result.put("clientIp", UserContextHolder.getClientIp());
        result.put("isAdmin", UserContextHolder.isAdmin());
        result.put("isMobile", UserContextHolder.isMobile());
        result.put("traceId", UserContextHolder.getTraceId());
        result.put("roles", UserContextHolder.getRoles());
        result.put("permissions", UserContextHolder.getPermissions());
        
        // 权限测试
        result.put("hasAdminRole", UserContextHolder.hasRole("admin"));
        result.put("hasUserRole", UserContextHolder.hasRole("user"));
        result.put("hasMenuAddPerm", UserContextHolder.hasPermission("system:menu:add"));
        
        return Result.success(result);
    }

    /**
     * 无需登录的测试（只获取请求信息）
     * GET /auth/test/request-info
     */
    @GetMapping("/request-info")
    public Result<Map<String, Object>> requestInfo() {
        UserContext ctx = UserContextHolder.get();
        Map<String, Object> result = new HashMap<>();
        
        if (ctx != null) {
            result.put("clientIp", ctx.getClientIp());
            result.put("userAgent", ctx.getUserAgent());
            result.put("requestUri", ctx.getRequestUri());
            result.put("requestMethod", ctx.getRequestMethod());
            result.put("deviceType", ctx.getDeviceType());
            result.put("browser", ctx.getBrowser());
            result.put("os", ctx.getOs());
            result.put("traceId", ctx.getTraceId());
            result.put("requestTime", ctx.getRequestTime());
            result.put("isLoggedIn", ctx.getUserId() != null);
        } else {
            result.put("error", "上下文为空");
        }
        
        return Result.success(result);
    }
}
