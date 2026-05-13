package com.botter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 数据查询服务启动类
 * 提供国家寿命数据、个人健康数据的查询与管理
 *
 * @author Botter
 */
@SpringBootApplication
@MapperScan("com.botter.**.mapper")
public class DataStartApplication {
    public static void main(String[] args) {
        SpringApplication.run(DataStartApplication.class, args);
    }
}
