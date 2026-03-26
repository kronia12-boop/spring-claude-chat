package com.example.claudechat.service;

import com.example.claudechat.dto.ChatRequest;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Ollama REST API 연동 서비스
 *
 * [Ollama API 구조]
 * Ollama는 OpenAI 호환 API를 제공합니다.
 *
 * 일반 응답:
 *   POST http://localhost:11434/v1/chat/completions
 *   Request:  { "model": "llama3.2", "messages": [...], "stream": false }
 *   Response: { "choices": [{ "message": { "content": "응답 텍스트" } }] }
 *
 * 스트리밍 응답 (stream: true):
 *   동일 엔드포인트, SSE 형식으로 토큰 단위 전송
 *   data: {"choices":[{"delta":{"content":"안"},"finish_reason":null}]}
 *   data: {"choices":[{"delta":{"content":"녕"},"finish_reason":null}]}
 *   data: [DONE]
 *
 * [학습 포인트]
 * 이 구조는 Claude API, OpenAI API와 거의 동일합니다.
 * provider가 바뀌어도 HTTP 요청/응답 구조만 파악하면 동일하게 적용 가능.
 */
@Service
public class ClaudeService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ollama.base-url}")
    private String baseUrl;

    @Value("${ollama.model}")
    private String model;

    @Value("${ai.system-prompt}")
    private String systemPrompt;

    public ClaudeService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    // =========================================================
    // 일반 채팅 (동기 방식)
    // =========================================================

    public String chat(String userMessage, List<ChatRequest.MessageItem> history) {
        OllamaRequest request = buildRequest(userMessage, history, false);

        OllamaResponse response = restTemplate.postForObject(
                baseUrl + "/v1/chat/completions",
                request,
                OllamaResponse.class
        );

        if (response == null || response.choices == null || response.choices.isEmpty()) {
            return "(응답 없음)";
        }
        return response.choices.get(0).message.content;
    }

    // =========================================================
    // 스트리밍 채팅 (SSE 라인 단위 파싱)
    //
    // [학습 포인트 - RestTemplate 스트리밍]
    // restTemplate.execute()의 ResponseExtractor를 활용하면
    // HTTP 응답 바디를 스트림으로 읽을 수 있습니다.
    // 이 메서드는 블로킹이므로 Controller에서 별도 스레드로 실행합니다.
    // =========================================================

    public void streamChat(String userMessage, List<ChatRequest.MessageItem> history,
                           SseEmitter emitter) {
        OllamaRequest request = buildRequest(userMessage, history, true);

        try {
            String requestBody = objectMapper.writeValueAsString(request);

            restTemplate.execute(
                    URI.create(baseUrl + "/v1/chat/completions"),
                    HttpMethod.POST,
                    // RequestCallback: 요청 헤더/바디 설정
                    clientReq -> {
                        clientReq.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                        clientReq.getBody().write(requestBody.getBytes("UTF-8"));
                    },
                    // ResponseExtractor: 응답 바디를 라인 단위로 처리
                    response -> {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(response.getBody(), "UTF-8"))) {

                            String line;
                            while ((line = reader.readLine()) != null) {
                                if (line.isEmpty()) continue;

                                // SSE 형식: "data: {...}" 또는 "data: [DONE]"
                                if (!line.startsWith("data: ")) continue;

                                String data = line.substring(6).trim();

                                if ("[DONE]".equals(data)) break;

                                // JSON에서 content 토큰 추출
                                String token = extractToken(data);
                                if (token != null && !token.isEmpty()) {
                                    emitter.send(SseEmitter.event()
                                            .name("message")
                                            .data(token));
                                }
                            }
                        }
                        emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                        emitter.complete();
                        return null;
                    }
            );
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    }

    // =========================================================
    // 내부 헬퍼 메서드
    // =========================================================

    private OllamaRequest buildRequest(String userMessage,
                                        List<ChatRequest.MessageItem> history,
                                        boolean stream) {
        List<OllamaMessage> messages = new ArrayList<>();

        // 시스템 프롬프트 (AI 역할 정의)
        messages.add(new OllamaMessage("system", systemPrompt));

        // 이전 대화 히스토리
        if (history != null) {
            for (ChatRequest.MessageItem item : history) {
                messages.add(new OllamaMessage(item.getRole(), item.getContent()));
            }
        }

        // 현재 사용자 메시지
        messages.add(new OllamaMessage("user", userMessage));

        return new OllamaRequest(model, messages, stream);
    }

    private String extractToken(String json) {
        try {
            StreamChunk chunk = objectMapper.readValue(json, StreamChunk.class);
            if (chunk.choices != null && !chunk.choices.isEmpty()) {
                StreamChunk.Choice choice = chunk.choices.get(0);
                if (choice.delta != null && choice.delta.content != null) {
                    return choice.delta.content;
                }
            }
        } catch (Exception ignored) {
            // 파싱 실패 시 무시 (일부 청크는 content가 없을 수 있음)
        }
        return null;
    }

    // =========================================================
    // Ollama API 요청/응답 내부 DTO
    // =========================================================

    static class OllamaRequest {
        public String model;
        public List<OllamaMessage> messages;
        public boolean stream;

        OllamaRequest(String model, List<OllamaMessage> messages, boolean stream) {
            this.model = model;
            this.messages = messages;
            this.stream = stream;
        }
    }

    static class OllamaMessage {
        public String role;
        public String content;

        OllamaMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class OllamaResponse {
        public List<Choice> choices;

        @JsonIgnoreProperties(ignoreUnknown = true)
        static class Choice {
            public OllamaMessage message;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class StreamChunk {
        public List<Choice> choices;

        @JsonIgnoreProperties(ignoreUnknown = true)
        static class Choice {
            public Delta delta;
            @JsonProperty("finish_reason")
            public String finishReason;

            @JsonIgnoreProperties(ignoreUnknown = true)
            static class Delta {
                public String content;
            }
        }
    }
}
