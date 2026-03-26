package com.example.claudechat.dto;

import java.util.List;

/**
 * 채팅 요청 DTO (Data Transfer Object)
 * <p>
 * 프론트엔드에서 전송하는 JSON 구조:
 * {
 *   "message": "사용자가 입력한 메시지",
 *   "history": [
 *     {"role": "user",      "content": "이전 사용자 메시지"},
 *     {"role": "assistant", "content": "이전 Claude 응답"}
 *   ]
 * }
 * <p>
 * [학습 포인트]
 * - history를 클라이언트가 관리하고 매 요청마다 전송 → Stateless 설계
 * - Claude API는 매 요청마다 전체 대화 히스토리를 받아야 문맥을 인식함
 *   (Claude 자체는 이전 대화를 기억하지 않음 — API 레벨에서 stateless)
 */
public class ChatRequest {

    private String message;
    private List<MessageItem> history;

    public ChatRequest() {}

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<MessageItem> getHistory() { return history; }
    public void setHistory(List<MessageItem> history) { this.history = history; }

    /**
     * 대화 히스토리의 개별 메시지 항목
     */
    public static class MessageItem {
        private String role;    // "user" 또는 "assistant"
        private String content; // 메시지 내용

        public MessageItem() {}

        public MessageItem(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }
}
