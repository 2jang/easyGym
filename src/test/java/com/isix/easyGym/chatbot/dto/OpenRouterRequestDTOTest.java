package com.isix.easyGym.chatbot.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** OpenRouter 로 보내는 요청 JSON 의 모양을 확인한다. 스프링과 DB 없이 돈다. */
class OpenRouterRequestDTOTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("시스템 프롬프트에 캐시 표시가 붙고, 처리 업체 순서가 함께 간다")
    void systemPromptCarriesCacheMarkAndProviderOrder() throws Exception {
        OpenRouterRequestDTO request = new OpenRouterRequestDTO("anthropic/claude-haiku-5.5", List.of(
                OpenRouterRequestDTO.Message.cached("system", "사이트 안내와 업체 목록"),
                new OpenRouterRequestDTO.Message("user", "강남 헬스장 추천해 줘")), true);
        request.setReasoning(new OpenRouterRequestDTO.Reasoning("low"));
        request.setProvider(new OpenRouterRequestDTO.Provider(List.of("anthropic")));

        JsonNode json = mapper.readTree(mapper.writeValueAsString(request));

        JsonNode system = json.path("messages").get(0);
        assertThat(system.path("role").asText()).isEqualTo("system");
        assertThat(system.path("content").isArray()).isTrue();
        assertThat(system.path("content").size()).isEqualTo(1);
        JsonNode part = system.path("content").get(0);
        assertThat(part.path("type").asText()).isEqualTo("text");
        assertThat(part.path("text").asText()).isEqualTo("사이트 안내와 업체 목록");
        assertThat(part.path("cache_control").path("type").asText()).isEqualTo("ephemeral");

        JsonNode user = json.path("messages").get(1);
        assertThat(user.path("role").asText()).isEqualTo("user");
        assertThat(user.path("content").isTextual()).isTrue();
        assertThat(user.path("content").asText()).isEqualTo("강남 헬스장 추천해 줘");

        assertThat(json.path("provider").path("order").size()).isEqualTo(1);
        assertThat(json.path("provider").path("order").get(0).asText()).isEqualTo("anthropic");
        assertThat(json.path("reasoning").path("effort").asText()).isEqualTo("low");
        assertThat(json.path("stream").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("추론 강도와 처리 업체를 정하지 않으면 요청에 넣지 않는다")
    void emptySettingsAreLeftOut() throws Exception {
        OpenRouterRequestDTO request = new OpenRouterRequestDTO("anthropic/claude-haiku-5.5",
                List.of(new OpenRouterRequestDTO.Message("user", "질문")), true);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(request));

        assertThat(json.has("provider")).isFalse();
        assertThat(json.has("reasoning")).isFalse();
    }
}
