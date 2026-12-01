package com.isix.easyGym.chatbot.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenRouterRequestDTO {
    private String model;
    private List<Message> messages;
    private boolean stream;
    /** 추론 강도(예: {"effort": "low"}). 비어 있으면 요청에 넣지 않는다. */
    private Reasoning reasoning;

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

    public void setReasoning(Reasoning reasoning) { this.reasoning = reasoning; }

    public static class Message {
        private String role;
        private String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }

        // Getters
        public String getRole() { return role; }
        public String getContent() { return content; }
    }

    public static class Reasoning {
        private final String effort;

        public Reasoning(String effort) {
            this.effort = effort;
        }

        public String getEffort() { return effort; }
    }
}
