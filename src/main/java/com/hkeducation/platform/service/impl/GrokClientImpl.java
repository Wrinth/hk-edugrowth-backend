package com.hkeducation.platform.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.service.GrokClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Grok 2.5 Flash API 客戶端實現。
 *
 * <p>API Key 只經環境變數注入並以請求頭傳送；日誌只記狀態與耗時，
 * 嚴禁列印提示詞、回覆內容或 API Key。</p>
 *
 * @author hk-education-platform team
 */
@Service
public class GrokClientImpl implements GrokClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(GrokClientImpl.class);

    /** xAI Chat Completions 接口路徑（OpenAI 相容格式）。 */
    private static final String CHAT_COMPLETIONS_PATH = "/v1/chat/completions";

    /** 應用配置。 */
    private final AppProperties properties;

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /** HTTP 客戶端。 */
    private final RestClient restClient;

    /**
     * 建立 Grok 客戶端。
     *
     * @param properties   應用配置
     * @param objectMapper JSON 處理器
     */
    public GrokClientImpl(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(properties.getAi().getTimeoutSeconds());
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .baseUrl(properties.getAi().getGrokBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String generateText(String prompt) {
        String apiKey = properties.getAi().getGrokApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GROK_API_KEY is not configured");
        }
        long startMillis = System.currentTimeMillis();
        try {
            String responseBody = restClient.post()
                    .uri(CHAT_COMPLETIONS_PATH)
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildRequestBody(prompt))
                    .retrieve()
                    .body(String.class);
            String text = extractText(responseBody);
            LOGGER.info("Grok call succeeded, elapsedMs={}",
                    System.currentTimeMillis() - startMillis);
            return text;
        } catch (Exception exception) {
            LOGGER.warn("Grok call failed, type={}, elapsedMs={}",
                    exception.getClass().getSimpleName(),
                    System.currentTimeMillis() - startMillis);
            throw new IllegalStateException("Grok call failed", exception);
        }
    }

    private String buildRequestBody(String prompt) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getAi().getGrokModel());
        ArrayNode messages = root.putArray("messages");
        ObjectNode message = messages.addObject();
        message.put("role", "user");
        message.put("content", prompt);
        root.put("temperature", 0.4);
        root.putObject("response_format").put("type", "json_object");
        try {
            return objectMapper.writeValueAsString(root);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to build Grok request", exception);
        }
    }

    private String extractText(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode textNode = root.path("choices").path(0)
                    .path("message").path("content");
            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                throw new IllegalStateException("Grok response has no text");
            }
            return textNode.asText();
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse Grok response", exception);
        }
    }
}
