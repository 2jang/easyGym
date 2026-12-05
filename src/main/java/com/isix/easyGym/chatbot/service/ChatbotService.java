package com.isix.easyGym.chatbot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.isix.easyGym.chatbot.dto.OpenRouterRequestDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Service
public class ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final ChatbotPromptService promptService;
    private final String modelName;
    private final String reasoningEffort;
    private final List<String> providerOrder;

    @Value("${openrouter.api.key}")
    private String openRouterApiKey;

    @Autowired
    public ChatbotService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper,
                          ChatbotPromptService promptService,
                          @Value("${openrouter.api.url}") String openRouterApiUrl,
                          @Value("${openrouter.model}") String modelName,
                          @Value("${openrouter.reasoning-effort:}") String reasoningEffort,
                          @Value("${openrouter.provider-order:}") String providerOrder) {
        this.webClient = webClientBuilder.baseUrl(openRouterApiUrl).build();
        this.objectMapper = objectMapper;
        this.promptService = promptService;
        this.modelName = modelName;
        this.reasoningEffort = reasoningEffort;
        this.providerOrder = Arrays.stream(providerOrder.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
    }

    @Async // 중요: 이 메소드를 별도의 스레드에서 비동기적으로 실행
    public void streamChatResponse(String question, SseEmitter emitter) {
        // 사이트 안내와 업체 목록을 시스템 프롬프트로 함께 보낸다(ChatbotPromptService).
        // 업체 목록이 바뀌지 않는 동안은 요청마다 같은 글이라 캐시 표시를 붙인다.
        OpenRouterRequestDTO.Message systemMessage =
                OpenRouterRequestDTO.Message.cached("system", promptService.systemPrompt());
        OpenRouterRequestDTO.Message userMessage = new OpenRouterRequestDTO.Message("user", question);
        OpenRouterRequestDTO request = new OpenRouterRequestDTO(
                modelName,
                List.of(systemMessage, userMessage),
                true
        );
        if (!reasoningEffort.isBlank()) {
            request.setReasoning(new OpenRouterRequestDTO.Reasoning(reasoningEffort));
        }
        if (!providerOrder.isEmpty()) {
            request.setProvider(new OpenRouterRequestDTO.Provider(providerOrder));
        }

        webClient.post()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + openRouterApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class) // 응답을 Flux<String>으로 받음
                .doOnComplete(emitter::complete) // 스트림이 끝나면 SseEmitter도 완료
                .doOnError(emitter::completeWithError) // 에러 발생 시 SseEmitter도 에러와 함께 완료
                .subscribe(chunk -> { // 각 데이터 조각(chunk)을 받을 때마다 처리
                    try {
                        // "data: " 접두사 제거 및 파싱
                        String cleanChunk = stripPrefix(chunk);
                        if (!cleanChunk.isEmpty() && !cleanChunk.equals("[DONE]")) {
                            String content = parseOpenRouterChunk(cleanChunk);
                            if (content != null && !content.isEmpty()) {
                                // 조각을 JSON 문자열로 감싸 보낸다. SSE 는 줄바꿈을 구분자로 쓰고
                                // "data:" 뒤의 공백 한 칸을 브라우저가 지우므로, 그대로 보내면
                                // 조각 앞의 띄어쓰기와 줄바꿈이 사라진다(footer.jsp 가 JSON.parse 로 푼다).
                                emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(content)));
                            }
                        }
                    } catch (IOException e) {
                        log.error("SseEmitter send error", e);
                        emitter.completeWithError(e);
                    }
                });
    }

    private String stripPrefix(String rawEventData) {
        if (rawEventData.startsWith("data: ")) {
            return rawEventData.substring("data: ".length()).trim();
        }
        return rawEventData.trim();
    }

    private String parseOpenRouterChunk(String jsonChunk) {
        try {
            JsonNode rootNode = objectMapper.readTree(jsonChunk);
            logUsage(rootNode);
            JsonNode choicesNode = rootNode.path("choices");
            if (choicesNode.isArray() && !choicesNode.isEmpty()) {
                JsonNode firstChoice = choicesNode.get(0);
                JsonNode deltaNode = firstChoice.path("delta");
                JsonNode contentNode = deltaNode.path("content");
                if (contentNode.isTextual()) {
                    return contentNode.asText();
                }
            }
        } catch (Exception e) {
            log.error("OpenRouter 청크 파싱 오류. Chunk: '{}'", jsonChunk, e);
        }
        return "";
    }

    /** 마지막 조각에 실려 오는 사용량(캐시 읽기·쓰기 포함)과 처리 업체를 기록한다. */
    private void logUsage(JsonNode chunk) {
        JsonNode usage = chunk.path("usage");
        if (!usage.isObject()) {
            return;
        }
        JsonNode details = usage.path("prompt_tokens_details");
        JsonNode cost = usage.path("cost");
        log.info("챗봇 사용량: 처리 {}, 입력 {}토큰(캐시 읽기 {}, 캐시 쓰기 {}), 출력 {}토큰, 비용 ${}",
                chunk.path("provider").asText("?"),
                usage.path("prompt_tokens").asText("?"),
                details.path("cached_tokens").asInt(0),
                details.path("cache_write_tokens").asInt(0),
                usage.path("completion_tokens").asText("?"),
                cost.isNumber() ? cost.decimalValue().toPlainString() : "?");
    }
}