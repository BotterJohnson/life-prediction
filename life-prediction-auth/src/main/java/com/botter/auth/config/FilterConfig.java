package com.botter.auth.config;

import com.botter.common.filter.TraceIdFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Filter 配置类
 * 
 * 注册 TraceIdFilter 用于链路追踪
 * 
 * @author Botter
 * @date 2024-11-27
 */
@Configuration
public class FilterConfig {

    /**
     * 注册链路追踪 Filter
     * 设置最高优先级，确保在所有 Filter 之前执行
     */
    @Bean
    public FilterRegistrationBean<TraceIdFilter> traceIdFilterRegistration() {
        FilterRegistrationBean<TraceIdFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new TraceIdFilter());
        registration.addUrlPatterns("/*");
        registration.setName("traceIdFilter");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
