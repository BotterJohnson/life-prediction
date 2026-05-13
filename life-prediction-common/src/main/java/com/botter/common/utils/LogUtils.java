package com.botter.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * 日志工具类
 * 
 * @author Botter
 * @date 2024-11-06
 * @description 提供统一的日志记录方法，支持链路追踪和性能监控
 * 
 * 说明：此类是纯日志工具，不依赖 servlet，可在任何模块中使用
 * 链路追踪的初始化和清理由 gateway 模块的 TraceIdInterceptor 负责
 * 
 * 使用说明：
 * 1. 在 gateway 的拦截器中自动初始化链路ID
 * 2. 在业务代码中使用 logBusiness()、logPerformance()、logError() 等方法
 * 3. 在拦截器的 afterCompletion 中自动清理链路ID
 * 
 * 好处：
 * - 统一日志格式，便于日志搜索和分析
 * - 支持链路追踪，便于定位分布式问题
 * - 自动记录性能指标，便于性能优化
 * - 减少重复代码，提高开发效率
 * - common 模块保持独立，不依赖 web 框架
 */
@Slf4j
public class LogUtils {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String USER_ID_KEY = "userId";
    private static final String REQUEST_ID_KEY = "requestId";

    /**
     * 初始化链路追踪ID
     * 说明：在请求入口处调用，为本次请求生成唯一的追踪ID
     * 用途：便于在分布式系统中追踪完整的请求链路
     */
    public static void initTraceId() {
        MDC.put(TRACE_ID_KEY, UUID.randomUUID().toString());
    }

    /**
     * 初始化链路追踪ID（指定ID）
     * 说明：如果已有追踪ID，可以直接设置
     * 用途：与外部系统集成时使用
     */
    public static void initTraceId(String traceId) {
        MDC.put(TRACE_ID_KEY, traceId);
    }

    /**
     * 设置用户ID
     * 说明：在用户认证后调用，便于追踪用户操作
     */
    public static void setUserId(String userId) {
        MDC.put(USER_ID_KEY, userId);
    }

    /**
     * 清理链路追踪信息
     * 说明：在请求结束时调用，防止线程池中的线程信息污染
     * 重要：必须在 finally 块中调用，确保一定会执行
     */
    public static void clearTraceId() {
        MDC.remove(TRACE_ID_KEY);
        MDC.remove(USER_ID_KEY);
        MDC.remove(REQUEST_ID_KEY);
    }

    /**
     * 记录业务日志
     * 说明：用于记录业务相关的信息
     * 例如：用户操作、业务流程等
     */
    public static void logBusiness(String message, Object... args) {
        log.info("【业务日志】{}", String.format(message, args));
    }

    /**
     * 记录性能日志
     * 说明：用于记录性能相关的信息
     * 例如：接口耗时、数据库查询耗时等
     * 用途：便于性能监控和优化
     */
    public static void logPerformance(String operation, long duration) {
        if (duration > 1000) {
            // 超过1秒的操作，使用WARN级别告警
            log.warn("【性能警告】操作: {}, 耗时: {}ms", operation, duration);
        } else if (duration > 500) {
            // 超过500ms的操作，使用INFO级别
            log.info("【性能监控】操作: {}, 耗时: {}ms", operation, duration);
        } else {
            // 正常操作，使用DEBUG级别
            log.debug("【性能监控】操作: {}, 耗时: {}ms", operation, duration);
        }
    }

    /**
     * 记录错误日志
     * 说明：用于记录系统错误
     * 例如：异常、错误状态等
     * 用途：便于错误追踪和问题定位
     */
    public static void logError(String message, Throwable throwable) {
        log.error("【系统错误】{}", message, throwable);
    }

    /**
     * 记录警告日志
     * 说明：用于记录警告信息
     * 例如：资源不足、配置异常等
     */
    public static void logWarn(String message, Object... args) {
        log.warn("【警告】{}", String.format(message, args));
    }

    /**
     * 记录调试日志
     * 说明：用于记录调试信息
     * 例如：变量值、执行流程等
     * 注意：仅在DEBUG级别时输出
     */
    public static void logDebug(String message, Object... args) {
        if (log.isDebugEnabled()) {
            log.debug("【调试】{}", String.format(message, args));
        }
    }

    /**
     * 获取当前的链路追踪ID
     * 说明：用于在日志中手动输出追踪ID
     * 返回值：如果未初始化，返回 "N/A"
     */
    public static String getTraceId() {
        String traceId = MDC.get(TRACE_ID_KEY);
        return traceId != null ? traceId : "N/A";
    }

    /**
     * 性能监控装饰器
     * 说明：用于监控方法执行时间
     * 用法：
     * long startTime = System.currentTimeMillis();
     * try {
     *     // 执行业务逻辑
     * } finally {
     *     LogUtils.recordPerformance("methodName", startTime);
     * }
     */
    public static void recordPerformance(String operationName, long startTime) {
        long duration = System.currentTimeMillis() - startTime;
        logPerformance(operationName, duration);
    }
}
