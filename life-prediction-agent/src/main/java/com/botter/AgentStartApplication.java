package com.botter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Hello world!
 *
 */
@SpringBootApplication(scanBasePackages = "com.botter")
public class AgentStartApplication
{
    public static void main( String[] args )
    {
        SpringApplication.run(AgentStartApplication.class);
    }
}
