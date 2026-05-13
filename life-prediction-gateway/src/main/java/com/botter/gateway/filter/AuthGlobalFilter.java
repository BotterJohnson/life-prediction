package com.botter.gateway.filter;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson2.JSON;
import com.botter.gateway.service.UserPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 认证过滤器 (WebFilter)
 *
 * @author botter
 * @description 处理请求认证，验证 Token，获取用户权限并传递给下游服务
 */
@Slf4j
@Component
public class AuthGlobalFilter implements WebFilter, Ordered {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    
    // Header 常量
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_ROLES_HEADER = "X-User-Roles";
    private static final String USER_PERMISSIONS_HEADER = "X-User-Permissions";

    private final UserPermissionService userPermissionService;

    public AuthGlobalFilter(UserPermissionService userPermissionService) {
        this.userPermissionService = userPermissionService;
    }

    /**
     * 白名单路径，不需要认证
     */
    private static final List<String> WHITE_LIST = Arrays.asList(
            "/auth/user/register",
            "/auth/user/login",
            "/auth/social/**",   // 社交登录
            "/auth/internal/**",  // 内部接口
            "/pre/**"  // Python 预测服务（已在 Python 服务层做认证）
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        log.debug("【认证过滤】请求路径: {}", path);

        // 检查是否在白名单中
        if (isWhitePath(path)) {
            log.debug("【认证过滤】白名单路径，放行: {}", path);
            return chain.filter(exchange);
        }

        // 获取token
        String token = getToken(request);
        if (token == null || token.isEmpty()) {
            log.warn("【认证失败】未携带token，拒绝访问: {}", path);
            return unauthorized(exchange.getResponse(), "未登录或登录已过期");
        }

        // 使用 Sa-Token 验证 token 并获取 userId
        Object loginId;
        try {
            loginId = StpUtil.getLoginIdByToken(token);
            if (loginId == null) {
                log.warn("【认证失败】token无效或已过期: {}", path);
                return unauthorized(exchange.getResponse(), "未登录或登录已过期");
            }
        } catch (Exception e) {
            log.warn("【认证失败】token验证异常: {}, 错误: {}", path, e.getMessage());
            return unauthorized(exchange.getResponse(), "未登录或登录已过期");
        }

        String userId = loginId.toString();
        log.debug("【认证成功】用户ID: {}, 路径: {}", userId, path);

        // 获取用户权限（从 Redis 缓存或 Auth 服务）
        return userPermissionService.getUserPermission(userId)
                .flatMap(permissionInfo -> {
                    // 将用户信息和权限通过 Header 传递给下游服务
                    ServerHttpRequest.Builder requestBuilder = request.mutate()
                            .header(USER_ID_HEADER, userId);
                    
                    // 角色列表（逗号分隔）
                    if (permissionInfo.getRoles() != null && !permissionInfo.getRoles().isEmpty()) {
                        String roles = String.join(",", permissionInfo.getRoles());
                        requestBuilder.header(USER_ROLES_HEADER, roles);
                    }
                    
                    // 权限列表（逗号分隔，URL编码防止特殊字符问题）
                    if (permissionInfo.getPermissions() != null && !permissionInfo.getPermissions().isEmpty()) {
                        String permissions = String.join(",", permissionInfo.getPermissions());
                        try {
                            permissions = URLEncoder.encode(permissions, StandardCharsets.UTF_8.name());
                        } catch (Exception e) {
                            log.warn("权限编码失败", e);
                        }
                        requestBuilder.header(USER_PERMISSIONS_HEADER, permissions);
                    }
                    
                    ServerHttpRequest mutatedRequest = requestBuilder.build();
                    ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
                    
                    return chain.filter(mutatedExchange);
                });
    }

    /**
     * 检查路径是否在白名单中
     */
    private boolean isWhitePath(String path) {
        return WHITE_LIST.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    /**
     * 从请求中获取token
     */
    private String getToken(ServerHttpRequest request) {
        // 优先从 satoken Header 获取（Sa-Token 默认）
        List<String> satokenHeaders = request.getHeaders().get("satoken");
        if (satokenHeaders != null && !satokenHeaders.isEmpty()) {
            String token = satokenHeaders.get(0);
            // 处理 token 前缀（如 "Botter xxx"）
            if (token.contains(" ")) {
                return token.substring(token.indexOf(" ") + 1);
            }
            return token;
        }

        // 从 Authorization Header 获取
        List<String> authHeaders = request.getHeaders().get("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty()) {
            String authHeader = authHeaders.get(0);
            if (authHeader.startsWith("Bearer ")) {
                return authHeader.substring(7);
            }
            return authHeader;
        }

        // 从Query参数中获取
        List<String> tokens = request.getQueryParams().get("token");
        if (tokens != null && !tokens.isEmpty()) {
            return tokens.get(0);
        }

        return null;
    }

    /**
     * 返回未授权响应
     */
    private Mono<Void> unauthorized(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");

        Map<String, Object> result = new HashMap<>();
        result.put("code", 401);
        result.put("message", message);
        result.put("data", null);

        byte[] bytes = JSON.toJSONString(result).getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}