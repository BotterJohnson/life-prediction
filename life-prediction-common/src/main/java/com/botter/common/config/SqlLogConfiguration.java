package com.botter.common.config;

import com.mybatisflex.core.audit.AuditManager;
import com.mybatisflex.core.audit.MessageCollector;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * SQL日志配置类
 * 
 * @author Botter
 * @date 2024-11-06
 * @description 配置SQL日志打印，包含参数填充和执行时间
 */
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "mybatis-flex.audit", name = "enable", havingValue = "true", matchIfMissing = true)
public class SqlLogConfiguration {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    @PostConstruct
    public void init() {
        // 开启SQL审计
        AuditManager.setAuditEnable(true);

        // 设置自定义的消息收集器
        AuditManager.setMessageCollector(new CustomMessageCollector());

        log.info("=================================================");
        log.info("SQL日志打印功能已开启");
        log.info("- 慢SQL阈值: 1000ms (WARN级别)");
        log.info("- 一般SQL阈值: 500ms (INFO级别)");
        log.info("- 正常SQL: DEBUG级别");
        log.info("=================================================");
    }

    /**
     * 自定义消息收集器
     * 说明：这是唯一的SQL审计收集器，避免与 MyBatisFlexConfiguration 重复配置
     * 功能：根据SQL执行时间自动选择日志级别，便于性能监控
     */
    private static class CustomMessageCollector implements MessageCollector {

        @Override
        public void collect(com.mybatisflex.core.audit.AuditMessage auditMessage) {
            // 获取SQL信息
            String sql = auditMessage.getFullSql();
            long elapsedTime = auditMessage.getElapsedTime();
            String currentTime = LocalDateTime.now().format(DATE_TIME_FORMATTER);

            // 构建日志信息（简化格式，便于日志聚合和搜索）
            // 原因：复杂的边框格式会导致日志文件体积过大，不利于日志分析
            String logMessage = String.format(
                "[%s] SQL耗时: %dms | SQL: %s",
                currentTime,
                elapsedTime,
                sql
            );

            // 根据执行时间选择日志级别
            // 这样做的好处：
            // 1. 慢SQL自动告警（WARN级别），便于快速定位性能问题
            // 2. 一般SQL用INFO级别，便于监控
            // 3. 正常SQL用DEBUG级别，减少日志输出
            if (elapsedTime > 1000) {
                // 慢SQL - WARN级别（超过1秒）
                log.warn("【慢SQL警告】{}", logMessage);
            } else if (elapsedTime > 500) {
                // 较慢SQL - INFO级别（超过500ms）
                log.info("【SQL执行】{}", logMessage);
            } else {
                // 正常SQL - DEBUG级别
                log.debug("【SQL执行】{}", logMessage);
            }
        }
    }
}