package com.hkeducation.platform.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.service.GeminiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Gemini 2.5 Flash API 客戶端實現。
 *
 * <p>API Key 只經環境變數注入並以請求頭傳送；日誌只記狀態與耗時，
 * 嚴禁列印提示詞、回覆內容或 API Key。</p>
 *
 * @author hk-education-platform team
 */
@Service
public class GeminiClientImpl implements GeminiClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiClientImpl.class);

    /** 生成內容接口路徑模板。 */
    private static final String GENERATE_PATH = "/v1beta/models/{model}:generateContent";

    /** 應用配置。 */
    private final AppProperties properties;

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /** HTTP 客戶端。 */
    private final RestClient restClient;

    /**
     * 建立 Gemini 客戶端。
     *
     * @param properties   應用配置
     * @param objectMapper JSON 處理器
     */
    public GeminiClientImpl(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(properties.getAi().getTimeoutSeconds());
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .baseUrl(properties.getAi().getGeminiBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String generateText(String prompt) {
        String apiKey = properties.getAi().getGeminiApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured");
        }
        long startMillis = System.currentTimeMillis();
        try {
            String responseBody = restClient.post()
                    .uri(GENERATE_PATH, properties.getAi().getGeminiModel())
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildRequestBody(prompt))
                    .retrieve()
                    .body(String.class);
            String text = extractText(responseBody);
            LOGGER.info("Gemini call succeeded, elapsedMs={}",
                    System.currentTimeMillis() - startMillis);
            return text;
        } catch (Exception exception) {
            LOGGER.warn("Gemini call failed, type={}, elapsedMs={}",
                    exception.getClass().getSimpleName(),
                    System.currentTimeMillis() - startMillis);
            throw new IllegalStateException("Gemini call failed", exception);
        }
    }

    private String buildRequestBody(String prompt) {
        ObjectNode root = objectMapper.createObjectNode();
        ArrayNode contents = root.putArray("contents");
        ObjectNode content = contents.addObject();
        ArrayNode parts = content.putArray("parts");
        parts.addObject().put("text", prompt);
        ObjectNode generationConfig = root.putObject("generationConfig");
        generationConfig.put("responseMimeType", "application/json");
        generationConfig.put("temperature", 0.4);
        try {
            return objectMapper.writeValueAsString(root);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to build Gemini request", exception);
        }
    }

    private String extractText(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode textNode = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");
            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                throw new IllegalStateException("Gemini response has no text");
            }
            return textNode.asText();
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse Gemini response", exception);
        }
    }
}
