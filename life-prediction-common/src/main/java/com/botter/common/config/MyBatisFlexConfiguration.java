package com.botter.common.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Flex配置类
 * 
 * @author Botter
 * @date 2024-11-06
 * @description MyBatis-Flex 配置类
 * 注意：SQL审计功能已统一由 SqlLogConfiguration 管理，避免重复配置
 * 原因：两个类都使用 AuditManager.setMessageCollector() 会导致后者覆盖前者，
 * 造成日志混乱。现在统一在 SqlLogConfiguration 中配置，确保只有一个消息收集器生效。
 */
@Slf4j
@Configuration
public class MyBatisFlexConfiguration {
    // SQL审计功能已由 SqlLogConfiguration 统一管理
    // 此类保留用于其他 MyBatis-Flex 相关配置
}