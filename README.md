# Spring Boot + Ollama 챗봇

Spring AI를 활용해 로컬 LLM(Ollama)과 연동하는 채팅 애플리케이션.
**완전 무료 — API Key, 인터넷 연결 불필요.**

---

## 기술 스택

| 항목 | 내용 |
|------|------|
| Spring Boot | 3.3.5 |
| Spring AI | 1.0.0 (ChatClient 추상화) |
| LLM 백엔드 | Ollama (로컬 실행) |
| 모델 (기본) | llama3.2 |
| 스트리밍 | SSE + Project Reactor (Flux) |

---

## 실행 전 준비: Ollama 설치 & 모델 다운로드

### 1단계 — Ollama 설치
https://ollama.com 에서 Windows/Mac/Linux 설치 파일 다운로드 후 설치.

설치 확인:
```bash
ollama --version
```

### 2단계 — 모델 다운로드
```bash
# 기본 모델 (경량, RAM 4GB+)
ollama pull llama3.2

# 코딩 특화 모델 추천 (RAM 8GB+)
ollama pull qwen2.5-coder

# 모델 목록 확인
ollama list
```

### 3단계 — Ollama 서버 실행
```bash
ollama serve
# → http://localhost:11434 에서 실행됨
# (설치 후 백그라운드 자동 실행되는 경우도 있음)
```

---

## 프로젝트 실행

```bash
cd projects/spring-claude-chat

# 빌드 + 실행
./mvnw spring-boot:run

# 브라우저 접속
# http://localhost:8080
```

---

## 프로젝트 구조

```
spring-claude-chat/
├── pom.xml
└── src/main/
    ├── java/com/example/claudechat/
    │   ├── ClaudeChatApplication.java     # Spring Boot 진입점
    │   ├── config/
    │   │   └── AnthropicConfig.java       # 현재 미사용 (주석 참고)
    │   ├── dto/
    │   │   ├── ChatRequest.java           # 요청 DTO
    │   │   └── ChatResponse.java          # 응답 DTO
    │   ├── service/
    │   │   └── ClaudeService.java         # Spring AI ChatClient 연동
    │   └── controller/
    │       └── ChatController.java        # REST 엔드포인트
    └── resources/
        ├── application.yml                # Ollama 모델/시스템 프롬프트 설정
        └── static/index.html              # 웹 채팅 UI
```

---

## API 엔드포인트

### POST /api/chat
일반 응답 (완성 후 반환)
```json
// 요청
{ "message": "Spring Boot와 eGov의 차이를 설명해줘", "history": [] }

// 응답
{ "success": true, "response": "..." }
```

### POST /api/chat/stream
스트리밍 응답 (토큰 단위 실시간)
```
data: Spring
data:  Boot
data: 는...
event: done
data: [DONE]
```

---

## 학습 포인트

### 1. Spring AI — Provider 독립적 설계

```
[내 코드]  →  [Spring AI ChatClient]  →  [Ollama]
                                      →  [Claude API]    ← 설정만 바꾸면 전환
                                      →  [OpenAI]
                                      →  [Gemini]
```

서비스 코드(`ClaudeService.java`)는 어떤 LLM을 쓰든 **동일**.
`application.yml`과 `pom.xml` 의존성만 교체하면 모델 전환 가능.

### 2. 대화 히스토리 관리

```java
// LLM은 stateless — 문맥 유지를 위해 매 요청마다 전체 히스토리 전송
chatClient.prompt()
    .messages([
        new UserMessage("이전 질문"),       // 히스토리
        new AssistantMessage("이전 답변"),  // 히스토리
        new UserMessage("현재 질문")        // 현재
    ])
    .call().content();
```

### 3. 스트리밍 구조

```
[브라우저 fetch]  →  POST /api/chat/stream
                         ↓
                   [SseEmitter 생성 후 즉시 반환]
                         ↓
                   [Flux<String>.subscribe() 비동기 실행]
                         ↓ 토큰마다
                   [emitter.send(token)] → [브라우저 ReadableStream]
```

### 4. 모델 교체 방법

**모델만 교체** (Ollama 내에서):
```yaml
# application.yml
spring.ai.ollama.chat.model: qwen2.5-coder  # 코딩 특화
```

**Claude API로 전환** (나중에 사용 가능할 때):
```xml
<!-- pom.xml: ollama → anthropic 교체 -->
<artifactId>spring-ai-anthropic-spring-boot-starter</artifactId>
```
```yaml
# application.yml
spring:
  ai:
    anthropic:
      api-key: ${ANTHROPIC_API_KEY}
      chat:
        model: claude-opus-4-6
```

---

## 모델 선택 가이드

| 모델 | RAM | 특징 | 용도 |
|------|-----|------|------|
| llama3.2 | 4GB+ | 경량·빠름 | 간단한 Q&A, 학습용 |
| llama3.1:8b | 8GB+ | 균형 | 일반 개발 질문 |
| qwen2.5-coder | 8GB+ | 코딩 특화 | 코드 생성·리뷰 ⭐ |
| mistral | 8GB+ | 균형 | 일반 목적 |
| codellama | 8GB+ | 코드 특화 | 코드만 다룰 때 |

---

## 트러블슈팅

**Q: `Connection refused localhost:11434`**
→ `ollama serve` 실행 확인

**Q: 모델이 없다는 오류**
→ `ollama pull llama3.2` 실행

**Q: IDE 경고 "not on the classpath"**
→ Maven 의존성 미다운로드 상태. `./mvnw dependency:resolve` 실행 후 IDE 재임포트

**Q: 응답이 너무 느림**
→ 더 작은 모델로 교체: `llama3.2` (3B → 2B 버전)
→ `application.yml`에서 `model: llama3.2:1b` 시도

**Q: 한국어 답변이 이상함**
→ 시스템 프롬프트에 "반드시 한국어로만 답변하세요" 강조 추가
→ 모델에 따라 한국어 능력 차이 있음. `qwen2.5` 계열이 한국어 성능 좋음
