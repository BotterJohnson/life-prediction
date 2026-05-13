package com.botter.common.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

/**
 * 链路追踪 Filter（Servlet 版本）
 * 
 * 用于下游微服务（Auth、Health、Prediction 等）从请求头获取 traceId/userId 并设置到 MDC
 * 
 * 使用方式：在服务的配置类中注册此 Filter
 * 
 * @author Botter
 */
@Slf4j
public class TraceIdFilter implements Filter {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String USER_ID_KEY = "userId";
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String USER_ID_HEADER = "X-User-Id";

    // ANSI 颜色码
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String GREEN = "\u001B[32m";
    private static final String BLUE = "\u001B[34m";
    private static final String CYAN = "\u001B[36m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED = "\u001B[31m";
    private static final String MAGENTA = "\u001B[35m";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        long startTime = System.currentTimeMillis();

        try {
            // 从请求头获取 traceId，如果没有则生成新的
            String traceId = httpRequest.getHeader(TRACE_ID_HEADER);
            if (traceId == null || traceId.isEmpty()) {
                traceId = generateTraceId();
            }

            // 从请求头获取 userId
            String userId = httpRequest.getHeader(USER_ID_HEADER);
            if (userId == null || userId.isEmpty()) {
                userId = "-";
            }

            // 设置到 MDC
            MDC.put(TRACE_ID_KEY, traceId);
            MDC.put(USER_ID_KEY, userId);

            // 记录请求开始
            log.info("{} {} {} | 客户端IP: {}",
                    colorize("▶ 请求开始", GREEN, true),
                    colorize(httpRequest.getMethod(), CYAN, false),
                    httpRequest.getRequestURI(),
                    getClientIp(httpRequest));
            // 执行后续过滤器和业务逻辑
            chain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            
            // 记录请求完成
            log.info("{} {} {} | 状态码: {} | 耗时: {}",
                    colorize("◀ 请求完成", BLUE, true),
                    colorize(httpRequest.getMethod(), CYAN, false),
                    httpRequest.getRequestURI(),
                    colorizeStatus(httpResponse.getStatus()),
                    colorizeDuration(duration));

            // 慢请求警告
            if (duration > 3000) {
                log.warn("{} {} {} 耗时 {}，超过3秒阈值",
                        colorize("⚠ 慢请求", RED, true),
                        httpRequest.getMethod(),
                        httpRequest.getRequestURI(),
                        colorizeDuration(duration));
            }

            // 清理 MDC
            MDC.clear();
        }
    }

    /**
     * 生成唯一的追踪ID
     */
    private String generateTraceId() {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        long timestamp = System.currentTimeMillis() % 1000000;
        return String.format("%06d%s", timestamp, uuid.substring(0, 8));
    }

    /**
     * 获取客户端真实IP
     */
    private String getClientIp(HttpServletRequest request) {
        String[] headerNames = {"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"};
        
        for (String headerName : headerNames) {
            String ip = request.getHeader(headerName);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }
        return request.getRemoteAddr();
    }

    // ==================== 颜色工具方法 ====================

    private String colorize(String text, String color, boolean bold) {
        if (bold) {
            return BOLD + color + text + RESET;
        }
        return color + text + RESET;
    }

    private String colorizeStatus(int statusCode) {
        String text = String.valueOf(statusCode);
        if (statusCode >= 200 && statusCode < 300) {
            return colorize(text, GREEN, true);
        } else if (statusCode >= 300 && statusCode < 400) {
            return colorize(text, CYAN, false);
        } else if (statusCode >= 400 && statusCode < 500) {
            return colorize(text, YELLOW, true);
        } else if (statusCode >= 500) {
            return colorize(text, RED, true);
        }
        return text;
    }

    private String colorizeDuration(long duration) {
        String text = duration + "ms";
        if (duration < 100) {
            return colorize(text, GREEN, false);
        } else if (duration < 500) {
            return colorize(text, CYAN, false);
        } else if (duration < 1000) {
            return colorize(text, YELLOW, true);
        } else {
            return colorize(text, RED, true);
        }
    }
}
