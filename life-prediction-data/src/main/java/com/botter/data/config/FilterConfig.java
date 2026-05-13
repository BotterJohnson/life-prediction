package com.botter.data.config;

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
 */
@Configuration
public class FilterConfig {

    /**
     * 注册链路追踪 Filter
     * 从网关传递的请求头中获取 traceId 和 userId，设置到 MDC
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
