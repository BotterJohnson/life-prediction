package com.botter.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Signal;
import reactor.util.context.Context;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 链路追踪 WebFilter（WebFlux 响应式版本）
 * 
 * @author Botter
 * @date 2024-11-26
 * @description 在 Spring Cloud Gateway 中管理链路追踪ID
 * 
 * 解决 WebFlux 环境下 MDC 不生效的问题：
 * 1. 使用 Reactor Context 在响应式链中传递追踪信息
 * 2. 在每个操作符执行时恢复 MDC 上下文
 * 3. 将 traceId 传递到下游微服务（通过请求头）
 * 
 * 记录内容：
 * - traceId：唯一请求追踪ID
 * - userId：用户ID（从认证信息中获取）
 * - 请求路径、方法、响应时间、状态码
 */
@Slf4j
@Component
public class TraceIdWebFilter implements WebFilter, Ordered {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String USER_ID_KEY = "userId";
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String USER_ID_HEADER = "X-User-Id";

    // Reactor Context Key - 用于在响应式链中传递 MDC 上下文
    private static final String CONTEXT_KEY = "MDC_CONTEXT";

    // ==================== ANSI 颜色码（仅控制台生效）====================
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    // 前景色
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String CYAN = "\u001B[36m";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // 记录请求开始时间
        long startTime = System.currentTimeMillis();
        
        // 从请求头获取或生成 traceId
        String traceId = Optional.ofNullable(exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER))
                .filter(s -> !s.isEmpty())
                .orElse(generateTraceId());
        
        // 从请求头获取 userId（如果存在）
        String userId = Optional.ofNullable(exchange.getRequest().getHeaders().getFirst(USER_ID_HEADER))
                .filter(s -> !s.isEmpty())
                .orElse("-");

        // 创建 MDC 上下文 Map
        Map<String, String> mdcContext = Map.of(
                TRACE_ID_KEY, traceId,
                USER_ID_KEY, userId
        );
        
        // 设置 MDC 并记录请求开始日志
        try {
            MDC.setContextMap(mdcContext);
            log.info("{} {} {} | 客户端IP: {}", 
                    colorize("▶ 请求开始", GREEN, true),
                    colorize(exchange.getRequest().getMethod().name(), CYAN, false),
                    exchange.getRequest().getURI().getPath(),
                    getClientIp(exchange));
        } finally {
            MDC.clear();
        }

        // 构建新的请求，添加 traceId 和 userId 到请求头（传递给下游微服务）
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(TRACE_ID_HEADER, traceId)
                .header(USER_ID_HEADER, userId)
                .build();
        
        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(mutatedRequest)
                .build();

        // 使用 Reactor Context 传递 MDC 上下文
        return chain.filter(mutatedExchange)
                .doOnEach(logOnEach(mdcContext))
                .contextWrite(Context.of(CONTEXT_KEY, mdcContext))
                .doFinally(signalType -> {
                    long duration = System.currentTimeMillis() - startTime;
                    try {
                        MDC.setContextMap(mdcContext);
                        String statusCode = String.valueOf(exchange.getResponse().getStatusCode());
                        String coloredStatus = colorizeStatus(statusCode);
                        String coloredDuration = colorizeDuration(duration);
                        
                        log.info("{} {} {} | 状态码: {} | 耗时: {}",
                                colorize("◀ 请求完成", BLUE, true),
                                colorize(exchange.getRequest().getMethod().name(), CYAN, false),
                                exchange.getRequest().getURI().getPath(),
                                coloredStatus,
                                coloredDuration);
                        
                        // 慢请求警告（超过3秒）
                        if (duration > 3000) {
                            log.warn("{} {} {} 耗时 {}，超过3秒阈值",
                                    colorize("⚠ 慢请求", RED, true),
                                    exchange.getRequest().getMethod(),
                                    exchange.getRequest().getURI().getPath(),
                                    coloredDuration);
                        }
                    } finally {
                        MDC.clear();
                    }
                });
    }

    /**
     * 在每个信号处理时恢复 MDC 上下文
     */
    private <T> Consumer<Signal<T>> logOnEach(Map<String, String> mdcContext) {
        return signal -> {
            if (!signal.isOnComplete() && !signal.isOnSubscribe()) {
                Optional<Map<String, String>> contextMap = signal.getContextView()
                        .getOrEmpty(CONTEXT_KEY);
                contextMap.ifPresent(MDC::setContextMap);
            }
        };
    }

    /**
     * 生成唯一的追踪ID
     * 格式：时间戳(6位) + UUID(8位) = 14位字符
     */
    private String generateTraceId() {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        long timestamp = System.currentTimeMillis() % 1000000;
        return String.format("%06d%s", timestamp, uuid.substring(0, 8));
    }

    /**
     * 获取客户端真实IP
     */
    private String getClientIp(ServerWebExchange exchange) {
        HttpHeaders headers = exchange.getRequest().getHeaders();
        
        // 按优先级检查各种代理头
        String[] headerNames = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP"
        };
        
        for (String headerName : headerNames) {
            String ip = headers.getFirst(headerName);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For 可能包含多个IP，取第一个
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }
        
        // 如果都没有，使用直连IP
        return Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(addr -> addr.getAddress().getHostAddress())
                .orElse("unknown");
    }

    @Override
    public int getOrder() {
        // 在 AuthGlobalFilter 之后执行，这样可以读取到 X-User-Id
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }

    // ==================== 颜色工具方法 ====================

    /**
     * 给文本添加颜色
     * @param text 文本
     * @param color 颜色码
     * @param bold 是否加粗
     */
    private String colorize(String text, String color, boolean bold) {
        if (bold) {
            return BOLD + color + text + RESET;
        }
        return color + text + RESET;
    }

    /**
     * 根据状态码着色
     * 2xx 绿色, 3xx 青色, 4xx 黄色, 5xx 红色
     */
    private String colorizeStatus(String statusCode) {
        if (statusCode == null || statusCode.equals("null")) {
            return colorize("UNKNOWN", MAGENTA, true);
        }
        
        if (statusCode.contains("2")) {
            return colorize(statusCode, GREEN, true);
        } else if (statusCode.contains("3")) {
            return colorize(statusCode, CYAN, false);
        } else if (statusCode.contains("4")) {
            return colorize(statusCode, YELLOW, true);
        } else if (statusCode.contains("5")) {
            return colorize(statusCode, RED, true);
        }
        return statusCode;
    }

    /**
     * 根据耗时着色
     * <100ms 绿色, 100-500ms 青色, 500-1000ms 黄色, >1000ms 红色
     */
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
