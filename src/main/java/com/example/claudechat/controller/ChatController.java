package com.example.claudechat.controller;

import com.example.claudechat.dto.ChatRequest;
import com.example.claudechat.dto.ChatResponse;
import com.example.claudechat.service.ClaudeService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ClaudeService chatService;

    public ChatController(ClaudeService chatService) {
        this.chatService = chatService;
    }

    /**
     * 일반 채팅
     * POST /api/chat
     */
    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ChatResponse.error("메시지를 입력해주세요."));
        }

        try {
            String reply = chatService.chat(request.getMessage(), request.getHistory());
            return ResponseEntity.ok(ChatResponse.success(reply));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(ChatResponse.error("AI 응답 오류: " + e.getMessage()));
        }
    }

    /**
     * 스트리밍 채팅
     * POST /api/chat/stream
     *
     * [학습 포인트]
     * streamChat()은 블로킹 메서드(라인 단위 읽기)이므로
     * CompletableFuture.runAsync()로 별도 스레드에서 실행합니다.
     * HTTP 스레드는 SseEmitter를 즉시 반환하고 연결만 유지합니다.
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);

        CompletableFuture.runAsync(() ->
                chatService.streamChat(request.getMessage(), request.getHistory(), emitter)
        );

        return emitter;
    }
}
