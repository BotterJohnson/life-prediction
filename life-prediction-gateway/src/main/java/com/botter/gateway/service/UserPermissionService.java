package com.botter.gateway.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 用户权限服务
 * 负责从 Auth 服务获取权限并缓存到 Redis
 *
 * @author Botter
 */
@Slf4j
@Service
public class UserPermissionService {

    private final ReactiveStringRedisTemplate redisTemplate;
    private final WebClient webClient;

    // Redis 缓存 key 前缀
    private static final String CACHE_KEY_PREFIX = "user:permission:";
    // 缓存过期时间（30分钟）
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    public UserPermissionService(ReactiveStringRedisTemplate redisTemplate, WebClient.Builder webClientBuilder) {
        this.redisTemplate = redisTemplate;
        // 使用服务发现调用 auth 服务
        this.webClient = webClientBuilder.baseUrl("http://life-prediction-auth").build();
    }

    /**
     * 获取用户权限信息（优先从缓存获取）
     */
    public Mono<UserPermissionInfo> getUserPermission(String userId) {
        String cacheKey = CACHE_KEY_PREFIX + userId;
        
        // 先查缓存
        return redisTemplate.opsForValue().get(cacheKey)
                .flatMap(cached -> {
                    log.debug("从 Redis 缓存获取用户权限: userId={}", userId);
                    return Mono.just(JSON.parseObject(cached, UserPermissionInfo.class));
                })
                .switchIfEmpty(
                    // 缓存没有，调用 Auth 服务
                    fetchFromAuthService(userId)
                        .flatMap(info -> {
                            // 存入缓存
                            String json = JSON.toJSONString(info);
                            return redisTemplate.opsForValue()
                                    .set(cacheKey, json, CACHE_TTL)
                                    .thenReturn(info);
                        })
                )
                .onErrorResume(e -> {
                    log.error("获取用户权限失败: userId={}, error={}", userId, e.getMessage());
                    // 出错时返回空权限，不阻塞请求
                    return Mono.just(new UserPermissionInfo());
                });
    }

    /**
     * 从 Auth 服务获取权限
     */
    private Mono<UserPermissionInfo> fetchFromAuthService(String userId) {
        log.debug("从 Auth 服务获取用户权限: userId={}", userId);
        
        return webClient.get()
                .uri("/internal/getUserRolePermission/{userId}", userId)
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> {
                    Map<String, Object> result = JSON.parseObject(response, new TypeReference<Map<String, Object>>() {});
                    if (result != null && Integer.valueOf(200).equals(result.get("code"))) {
                        Map<String, Object> data = (Map<String, Object>) result.get("data");
                        if (data != null) {
                            UserPermissionInfo info = new UserPermissionInfo();
                            info.setUserId(userId);
                            info.setRoles((List<String>) data.get("roles"));
                            info.setPermissions((List<String>) data.get("permissions"));
                            log.debug("Auth 服务返回权限: userId={}, roles={}, permissionCount={}", 
                                    userId, info.getRoles(), info.getPermissions() != null ? info.getPermissions().size() : 0);
                            return info;
                        }
                    }
                    log.warn("Auth 服务返回异常: {}", response);
                    return new UserPermissionInfo();
                })
                .onErrorResume(e -> {
                    log.error("调用 Auth 服务失败: userId={}, error={}", userId, e.getMessage());
                    return Mono.just(new UserPermissionInfo());
                });
    }

    /**
     * 清除用户权限缓存（用户权限变更时调用）
     */
    public Mono<Boolean> clearUserPermissionCache(String userId) {
        String cacheKey = CACHE_KEY_PREFIX + userId;
        return redisTemplate.delete(cacheKey).map(count -> count > 0);
    }

    /**
     * 用户权限信息
     */
    @Data
    public static class UserPermissionInfo {
        private String userId;
        private List<String> roles = Collections.emptyList();
        private List<String> permissions = Collections.emptyList();
    }
}
