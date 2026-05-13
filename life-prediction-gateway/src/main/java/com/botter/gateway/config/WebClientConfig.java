package com.botter.gateway.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * WebClient 配置
 * 用于 Gateway 调用其他微服务
 *
 * @author Botter
 */
@Configuration
public class WebClientConfig {

    /**
     * 负载均衡的 WebClient.Builder
     * 支持通过服务名调用（如 http://life-prediction-auth）
     */
    @Bean
    @LoadBalanced
    public WebClient.Builder loadBalancedWebClientBuilder() {
        return WebClient.builder();
    }
}
