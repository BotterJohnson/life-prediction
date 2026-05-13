package com.botter.auth.config;

import com.xkcoding.justauth.AuthRequestFactory;
import com.xkcoding.justauth.autoconfigure.JustAuthProperties;
import com.xkcoding.http.config.HttpConfig;
import me.zhyd.oauth.cache.AuthDefaultStateCache;
import me.zhyd.oauth.config.AuthConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.util.Locale;
import java.util.Map;

/**
 * 社交登录手动配置类，解决 Spring Boot 3 自动装配失效问题
 */
@Configuration
@EnableConfigurationProperties(JustAuthProperties.class)
public class SocialConfig {

    @Bean
    public AuthRequestFactory authRequestFactory(JustAuthProperties properties) {
        applyHttpConfig(properties);
        return new AuthRequestFactory(properties, AuthDefaultStateCache.INSTANCE);
    }

    /**
     * 修复 justauth-spring-boot-starter 1.4.0 的一个行为缺陷：
     * 只有配置了代理时才会把 timeout 写入 AuthConfig。
     * 这里提前把 timeout / proxy 显式灌入每个平台的 AuthConfig，确保 Google 这类外部平台即使不走代理也能拿到统一超时配置。
     */
    private void applyHttpConfig(JustAuthProperties properties) {
        if (properties == null || properties.getType() == null || properties.getType().isEmpty()) {
            return;
        }

        JustAuthProperties.JustAuthHttpConfig httpProperties = properties.getHttpConfig();
        int timeout = httpProperties != null ? httpProperties.getTimeout() : 0;
        Map<String, JustAuthProperties.JustAuthProxyConfig> proxyConfigMap =
                httpProperties != null ? httpProperties.getProxy() : null;

        properties.getType().forEach((source, config) -> configureSourceHttpConfig(source, config, timeout, proxyConfigMap));
    }

    private void configureSourceHttpConfig(
            String source,
            AuthConfig config,
            int timeout,
            Map<String, JustAuthProperties.JustAuthProxyConfig> proxyConfigMap
    ) {
        if (config == null) {
            return;
        }

        HttpConfig.HttpConfigBuilder builder = HttpConfig.builder();
        boolean hasHttpConfig = false;

        if (timeout > 0) {
            builder.timeout(timeout);
            hasHttpConfig = true;
        }

        JustAuthProperties.JustAuthProxyConfig proxyConfig = null;
        if (proxyConfigMap != null && source != null) {
            proxyConfig = proxyConfigMap.get(source.toUpperCase(Locale.ROOT));
        }

        if (isValidProxy(proxyConfig)) {
            builder.proxy(new Proxy(
                    Proxy.Type.valueOf(proxyConfig.getType().trim().toUpperCase(Locale.ROOT)),
                    new InetSocketAddress(proxyConfig.getHostname().trim(), proxyConfig.getPort())
            ));
            hasHttpConfig = true;
        }

        if (hasHttpConfig) {
            config.setHttpConfig(builder.build());
        }
    }

    private boolean isValidProxy(JustAuthProperties.JustAuthProxyConfig proxyConfig) {
        if (proxyConfig == null) {
            return false;
        }

        String type = proxyConfig.getType();
        String hostname = proxyConfig.getHostname();
        int port = proxyConfig.getPort();

        return type != null && !type.isBlank()
                && hostname != null && !hostname.isBlank()
                && port > 0;
    }
}
