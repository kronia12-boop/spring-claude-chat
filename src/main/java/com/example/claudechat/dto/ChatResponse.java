package com.example.claudechat.dto;

/**
 * 채팅 응답 DTO
 * <p>
 * 서버가 반환하는 JSON 구조:
 * 성공: {"success": true, "response": "Claude의 응답 텍스트"}
 * 실패: {"success": false, "error": "오류 메시지"}
 */
public class ChatResponse {

    private boolean success;
    private String response;
    private String error;

    // 정적 팩토리 메서드 (가독성 향상)
    public static ChatResponse success(String response) {
        ChatResponse res = new ChatResponse();
        res.success = true;
        res.response = response;
        return res;
    }

    public static ChatResponse error(String errorMessage) {
        ChatResponse res = new ChatResponse();
        res.success = false;
        res.error = errorMessage;
        return res;
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
