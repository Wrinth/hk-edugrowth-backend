package com.hkeducation.platform.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.common.enums.AbilityEnum;
import com.hkeducation.platform.common.enums.StageEnum;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.model.dto.AnonymousProfileDTO;
import com.hkeducation.platform.model.vo.PortfolioResultVO;
import com.hkeducation.platform.service.AiPortfolioService;
import com.hkeducation.platform.service.GeminiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 無狀態 AI 履歷服務實現：組裝香港升學專用中英雙語提示詞，調用 Gemini 2.5 Flash。
 *
 * <p>紅線：嚴禁列印 AnonymousProfileDTO 或提示詞內容到日誌；
 * 請求數據只在記憶體短暫存在，方法返回後即銷毀，不落庫。</p>
 *
 * @author hk-education-platform team
 */
@Service
public class AiPortfolioServiceImpl implements AiPortfolioService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiPortfolioServiceImpl.class);

    /** 系統提示詞版本，便於日後追蹤文案質量變化。 */
    private static final String PROMPT_VERSION = "hk-portfolio-v1";

    /** 推薦標籤最大長度。 */
    private static final int MAX_TAG_LENGTH = 20;

    /** 推薦標籤最大數量。 */
    private static final int MAX_TAG_COUNT = 5;

    /** 應用配置。 */
    private final AppProperties properties;

    /** Gemini 客戶端。 */
    private final GeminiClient geminiClient;

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /**
     * 建立 AI 履歷服務。
     *
     * @param properties   應用配置
     * @param geminiClient Gemini 客戶端
     * @param objectMapper JSON 處理器
     */
    public AiPortfolioServiceImpl(AppProperties properties, GeminiClient geminiClient,
                                  ObjectMapper objectMapper) {
        this.properties = properties;
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public PortfolioResultVO generatePortfolio(AnonymousProfileDTO profile) {
        String profileJson = serializeProfile(profile);
        if (profileJson.length() > properties.getAi().getMaxInputChars()) {
            throw new BusinessException(ResultCode.INPUT_TOO_LARGE);
        }
        try {
            String modelText = geminiClient.generateText(buildPrompt(profile, profileJson));
            return parseModelResult(modelText);
        } catch (Exception exception) {
            LOGGER.warn("AI portfolio generation degraded, type={}",
                    exception.getClass().getSimpleName());
            return PortfolioResultVO.degradedFallback();
        }
    }

    private String serializeProfile(AnonymousProfileDTO profile) {
        try {
            return objectMapper.writeValueAsString(profile);
        } catch (Exception exception) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "匿名檔案格式不合法");
        }
    }

    private String buildPrompt(AnonymousProfileDTO profile, String profileJson) {
        StageEnum stage = StageEnum.fromCode(profile.getStage());
        String stageDescription = stage == null ? profile.getStage() : stage.getDescription();
        return """
                你是香港升學顧問，專門為本地家長撰寫學生升學履歷（Portfolio）。
                提示詞版本：%s
                學生階段：%s
                匿名學生數據（JSON，不含姓名等個人識別資料）：%s

                嚴格要求：
                1. 只根據提供的數據撰寫，絕不捏造未記錄的成績、獎項或經歷；
                2. 中文使用繁體中文與香港升學用語（校網、呈分試、自行分配學位、DSE、JUPAS 等按階段適用）；
                3. 語氣客觀、積極，避免誇大與焦慮式表述；
                4. 指出五維能力中最低分維度，給出具體可行的補強建議；
                5. 只輸出 JSON，不要任何額外文字，結構如下：
                {"zh":"中文履歷文案","en":"English portfolio copy",
                 "diagnosisZh":"缺口診斷與補強建議（中文）",
                 "recommendationTags":["標籤1","標籤2"]}
                """.formatted(PROMPT_VERSION, stageDescription, profileJson);
    }

    private PortfolioResultVO parseModelResult(String modelText) {
        try {
            JsonNode root = objectMapper.readTree(modelText);
            String zh = root.path("zh").asText("");
            String en = root.path("en").asText("");
            if (zh.isBlank() || en.isBlank()) {
                throw new IllegalStateException("Model result missing zh/en");
            }
            PortfolioResultVO vo = new PortfolioResultVO();
            vo.setZh(zh);
            vo.setEn(en);
            vo.setDiagnosisZh(root.path("diagnosisZh").asText(""));
            vo.setRecommendationTags(parseTags(root.path("recommendationTags")));
            vo.setEngine(properties.getAi().getGeminiModel());
            vo.setDegraded(false);
            return vo;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse model result", exception);
        }
    }

    private List<String> parseTags(JsonNode tagsNode) {
        List<String> tags = new ArrayList<>();
        if (tagsNode.isArray()) {
            tagsNode.forEach(node -> {
                String tag = node.asText("").trim();
                if (!tag.isEmpty() && tag.length() <= MAX_TAG_LENGTH) {
                    tags.add(tag);
                }
            });
        }
        return tags.stream().limit(MAX_TAG_COUNT).collect(Collectors.toList());
    }

    /**
     * 取得五維能力中文名稱清單（供診斷文案組裝與測試使用）。
     *
     * @return 中文名稱清單
     */
    static List<String> abilityChineseNames() {
        List<String> names = new ArrayList<>();
        for (AbilityEnum ability : AbilityEnum.values()) {
            names.add(ability.getChineseName());
        }
        return names;
    }
}
