package com.example.claudechat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 진입점 (Entry Point)
 * <p>
 * @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan
 * - Spring Boot가 classpath를 스캔하여 Bean을 자동 등록합니다.
 */
@SpringBootApplication
public class ClaudeChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClaudeChatApplication.class, args);
    }
}
