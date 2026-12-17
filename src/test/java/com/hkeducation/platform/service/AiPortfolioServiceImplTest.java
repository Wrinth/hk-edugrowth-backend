package com.hkeducation.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.model.dto.AnonymousProfileDTO;
import com.hkeducation.platform.model.vo.PortfolioResultVO;
import com.hkeducation.platform.service.impl.AiPortfolioServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 履歷服務單元測試：成功解析、失敗降級、輸入超限。
 *
 * @author hk-education-platform team
 */
class AiPortfolioServiceImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private AnonymousProfileDTO sampleProfile() {
        AnonymousProfileDTO profile = new AnonymousProfileDTO();
        profile.setStage("primary");
        profile.setDistrict("沙田區");
        profile.setSchoolNet("91");
        profile.setTarget("升中派位");
        AnonymousProfileDTO.AbilityScoresDTO abilities =
                new AnonymousProfileDTO.AbilityScoresDTO();
        abilities.setAcademic(88);
        abilities.setLanguage(72);
        abilities.setArtsSports(64);
        abilities.setStem(91);
        abilities.setService(45);
        profile.setAbilities(abilities);
        AnonymousProfileDTO.AchievementRecordDTO record =
                new AnonymousProfileDTO.AchievementRecordDTO();
        record.setTitle("校際朗誦節冠軍");
        record.setCategory("language");
        record.setDate("2026-11-01");
        profile.setRecords(List.of(record));
        profile.setTrackedSchools(List.of("薄荷示範小學"));
        return profile;
    }

    @Test
    void shouldReturnStructuredResultWhenGeminiSucceeds() {
        GeminiClient stubClient = prompt -> """
                {"zh":"中文文案","en":"English copy","diagnosisZh":"加強社會服務",
                 "recommendationTags":["社會服務","沙田區"]}
                """;
        AiPortfolioService service = new AiPortfolioServiceImpl(
                new AppProperties(), stubClient, objectMapper);

        PortfolioResultVO result = service.generatePortfolio(sampleProfile());

        assertFalse(result.isDegraded());
        assertEquals("中文文案", result.getZh());
        assertEquals("gemini-2.5-flash", result.getEngine());
        assertEquals(2, result.getRecommendationTags().size());
    }

    @Test
    void shouldDegradeSafelyWhenGeminiFails() {
        GeminiClient failingClient = prompt -> {
            throw new IllegalStateException("Gemini call failed");
        };
        AiPortfolioService service = new AiPortfolioServiceImpl(
                new AppProperties(), failingClient, objectMapper);

        PortfolioResultVO result = service.generatePortfolio(sampleProfile());

        assertTrue(result.isDegraded());
        assertEquals("fallback", result.getEngine());
    }

    @Test
    void shouldRejectOversizedInputForCostControl() {
        AppProperties properties = new AppProperties();
        properties.getAi().setMaxInputChars(10);
        AiPortfolioService service = new AiPortfolioServiceImpl(
                properties, prompt -> "{}", objectMapper);

        assertThrows(BusinessException.class,
                () -> service.generatePortfolio(sampleProfile()));
    }
}
