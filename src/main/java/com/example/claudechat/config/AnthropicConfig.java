package com.example.claudechat.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * HTTP 클라이언트 설정
 *
 * [학습 포인트 - RestTemplate]
 * - eGov/Spring MVC의 표준 HTTP 클라이언트
 * - Ollama REST API 호출에 사용
 * - Spring Boot 2.7.x에서 자동 설정되지 않으므로 Bean 직접 등록
 */
@Configuration
public class AnthropicConfig {

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                // 연결 타임아웃: 5초 (Ollama 서버 응답 대기)
                .setConnectTimeout(Duration.ofSeconds(5))
                // 읽기 타임아웃: 120초 (LLM 응답 생성 시간 고려)
                .setReadTimeout(Duration.ofSeconds(120))
                .build();
    }
}
