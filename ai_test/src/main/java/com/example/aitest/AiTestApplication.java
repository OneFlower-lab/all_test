package com.example.aitest;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@MapperScan("com.example.aitest.mapper")
public class AiTestApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(AiTestApplication.class, args);
        Environment env = context.getEnvironment();
        String port = env.getProperty("server.port", "8080");
        System.out.println("\n----------------------------------------------------------");
        System.out.println("  Application is running!");
        System.out.println("  Knife4j API文档: http://localhost:" + port + "/doc.html");
        System.out.println("----------------------------------------------------------\n");
    }
}
