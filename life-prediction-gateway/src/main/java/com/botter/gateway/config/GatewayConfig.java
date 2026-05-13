package com.botter.gateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gateway配置类
 *
 * @author botter
 */
@Slf4j
@Configuration
public class GatewayConfig {

    /**
     * 配置路由（代码方式，可选）
     * 优先使用application.yml中的配置
     */
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        log.info("初始化Gateway路由配置");
        
        return builder.routes()
                // 可以在这里添加动态路由配置
                .build();
    }
}