package com.isix.easyGym.chatbot.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenRouterRequestDTO {
    private String model;
    private List<Message> messages;
    private boolean stream;
    /** 추론 강도(예: {"effort": "low"}). 비어 있으면 요청에 넣지 않는다. */
    private Reasoning reasoning;
    /** 먼저 보낼 처리 업체(예: {"order": ["anthropic"]}). 비어 있으면 요청에 넣지 않는다. */
    private Provider provider;

    public OpenRouterRequestDTO(String model, List<Message> messages, boolean stream) {
        this.model = model;
        this.messages = messages;
        this.stream = stream;
    }

    // Getters
    public String getModel() { return model; }
    public List<Message> getMessages() { return messages; }
    public boolean isStream() { return stream; }
    public Reasoning getReasoning() { return reasoning; }
    public Provider getProvider() { return provider; }

    public void setReasoning(Reasoning reasoning) { this.reasoning = reasoning; }
    public void setProvider(Provider provider) { this.provider = provider; }

    public static class Message {
        private final String role;
        /** 글 하나(String) 또는 캐시 표시를 붙인 조각 목록(List&lt;TextPart&gt;). */
        private final Object content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }

        private Message(String role, List<TextPart> content) {
            this.role = role;
            this.content = content;
        }

        /**
         * 캐시 표시를 붙인 메시지. 시스템 프롬프트처럼 요청마다 같은 앞부분에 쓴다.
         * OpenRouter 가 Anthropic 프롬프트 캐싱으로 넘겨, 5분 안에 오는 다음 요청은 이 부분을
         * 입력 가격의 1/10로 캐시에서 읽는다(처음 한 번은 캐시에 쓰는 값 1.25배).
         */
        public static Message cached(String role, String text) {
            return new Message(role, List.of(new TextPart("text", text, new CacheControl("ephemeral"))));
        }

        // Getters
        public String getRole() { return role; }
        public Object getContent() { return content; }
    }

    public record TextPart(String type, String text, @JsonProperty("cache_control") CacheControl cacheControl) {
    }

    public record CacheControl(String type) {
    }

    public static class Reasoning {
        private final String effort;

        public Reasoning(String effort) {
            this.effort = effort;
        }

        public String getEffort() { return effort; }
    }

    /** 같은 모델을 여러 업체가 처리하고 캐시는 업체마다 따로라서, 한 업체에 먼저 보내 캐시가 맞게 한다. */
    public record Provider(List<String> order) {
    }
}
