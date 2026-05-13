package com.botter.data.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置类
 * 配置路由拦截鉴权
 *
 * @author Botter
 */
@Slf4j
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
            SaRouter.match("/**")
                    .notMatch(
                            // 健康检查
                            "/actuator/**",
                            // Swagger文档
                            "/swagger-ui/**",
                            "/swagger-resources/**",
                            "/v3/api-docs/**",
                            "/webjars/**",
                            "/doc.html",
                            // 静态资源
                            "/static/**",
                            "/favicon.ico",
                            // 内部数据接口（仅限内网微服务调用）
                            "/internal/**"
                    )
                    .check(r -> {
                        StpUtil.checkLogin();
                        log.debug("用户已登录: loginId={}", StpUtil.getLoginId());
                    });
        })).addPathPatterns("/**");

        log.info("Sa-Token 路由拦截器已配置");
    }
}
