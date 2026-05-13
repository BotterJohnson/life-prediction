package com.botter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;

import java.lang.annotation.AnnotationTypeMismatchException;

/**
 * Gateway 网关启动类
 *
 * @author Botter
 * @description 寿命预测系统 - API 网关服务
 */
@Slf4j
@SpringBootApplication(
        exclude = {
                DataSourceAutoConfiguration.class, // 排除数据源自动配置
                DataSourceTransactionManagerAutoConfiguration.class // 排除事务管理器自动配置
        }
)
public class GateWayStartApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(GateWayStartApplication.class, args);
        log.info("=====================================================");
        log.info("  寿命预测系统 - Gateway 网关服务启动成功！");
        log.info("  端口: 10000");
        log.info("  日志系统: Log4j2 + SLF4J (via Lombok @Slf4j)");
        log.info("  链路追踪: traceId + userId");
        log.info("=====================================================");
    }
}
