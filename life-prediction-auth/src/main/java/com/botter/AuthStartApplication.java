package com.botter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Hello world!
 *
 */
@SpringBootApplication
@MapperScan("com.botter.**.mapper")
public class AuthStartApplication
{
    public static void main( String[] args )
    {
        SpringApplication.run(AuthStartApplication.class, args);
    }
}
