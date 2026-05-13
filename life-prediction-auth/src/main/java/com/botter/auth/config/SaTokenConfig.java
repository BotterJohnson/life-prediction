package com.botter.auth.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置类
 * 配置路由拦截鉴权，排除注册和登录接口
 *
 * @author Botter
 * @since 1.0
 */
@Slf4j
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    /**
     * 注册 Sa-Token 拦截器，进行路由拦截鉴权
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册 Sa-Token 拦截器
        registry.addInterceptor(new SaInterceptor(handle -> {
            // 指定拦截路由
            SaRouter.match("/**")
                    // 排除不需要认证的路由
                    .notMatch(
                            // 用户注册
                            "/user/register",
                            // 用户登录
                            "/user/login",
                            // 检查登录状态（可选，根据业务需求决定是否排除）
                            "/user/checkLogin",
                            // Swagger/OpenAPI 文档（如果有的话）
                            "/swagger-ui/**",
                            "/swagger-resources/**",
                            "/v3/api-docs/**",
                            "/webjars/**",
                            "/doc.html",
                            // 健康检查
                            "/actuator/**",
                            // 静态资源
                            "/static/**",
                            "/favicon.ico",
                            // 社交登录
                            "/social/**"
                    )
                    // 校验是否登录
                    .check(r -> {
                        StpUtil.checkLogin();
                        log.debug("用户已登录: loginId={}", StpUtil.getLoginId());
                    });
        })).addPathPatterns("/**");

        log.info("Sa-Token 路由拦截器已配置，排除路由: /user/register, /user/login, /user/checkLogin");
    }
}
