package com.hkeducation.platform.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.model.dto.TutoringQueryDTO;
import com.hkeducation.platform.model.entity.TutoringEntity;
import com.hkeducation.platform.model.vo.TutoringCardVO;
import com.hkeducation.platform.model.vo.TutoringEnrichmentVO;
import com.hkeducation.platform.model.vo.TutoringLegacyPageVO;
import com.hkeducation.platform.model.vo.TutoringPageVO;
import com.hkeducation.platform.model.vo.TutoringVO;
import com.hkeducation.platform.service.TutoringQueryService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 補習社查詢服務單元測試：分頁多選、輕量卡片、批量上限與舊版兼容。
 *
 * @author hk-education-platform team
 */
class TutoringQueryServiceImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private TutoringEntity tutoring(String id, String nameZh, String district,
                                    List<String> categories) {
        TutoringEntity entity = new TutoringEntity();
        entity.setId(id);
        entity.setNameZh(nameZh);
        entity.setDistrict(district);
        entity.setAddressZh(district + "示範道 2 號");
        entity.setRegistrationNo("REG-" + id);
        entity.setCourseCategories(categories);
        entity.setSession("全日");
        return entity;
    }

    private TutoringEnrichmentVO enrich(Object... pairs) {
        Map<String, Object> values = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.put((String) pairs[i], pairs[i + 1]);
        }
        try {
            RecordComponent[] components = TutoringEnrichmentVO.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = values.get(components[i].getName());
            }
            return TutoringEnrichmentVO.class.getDeclaredConstructor(types)
                    .newInstance(args);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private TutoringQueryService datasetService() {
        List<TutoringEntity> entities = new ArrayList<>();
        Map<String, TutoringEnrichmentVO> deep = new HashMap<>();

        TutoringEntity t1 = tutoring("t1", "甲補習社", "東區", List.of("補習"));
        t1.setNameEn("Alpha Tutorial");
        entities.add(t1);
        deep.put("t1", enrich("officialWebsite", "https://example.invalid",
                "coreSubjects", List.of("數學", "英文"), "classFormat", "小班",
                "referenceFeeRange", "HK$1,000–2,000",
                "studentReviewSummary", "口碑長文", "tutorBackgroundSummary", "師資長文",
                "minedAt", "2026-12-19", "status", "active"));

        entities.add(tutoring("t2", "乙語文中心", "灣仔區", List.of("語文")));
        entities.add(tutoring("t3", "丙補習社", "東區", List.of("補習", "音樂")));
        deep.put("t3", enrich("status", "closed", "minedAt", "2026-12-19"));
        entities.add(tutoring("t4", "丁音樂教室", "九龍城區", List.of("音樂")));
        entities.add(tutoring("t5", "戊補習社", "東區", List.of("補習")));

        return new TutoringQueryServiceImpl(() -> entities, deep::get,
                (id, prefix) -> Map.of(prefix + "sample", 3L), id -> 7L);
    }

    private List<String> ids(TutoringPageVO page) {
        return page.items().stream().map(TutoringCardVO::id).toList();
    }

    @Test
    void pageFiltersByDistrictsCategoryAndKeyword() {
        TutoringQueryService service = datasetService();

        TutoringQueryDTO districts = new TutoringQueryDTO();
        districts.setDistricts(List.of("東區", "灣仔區"));
        districts.setSize(2);
        districts.setPage(1);
        TutoringPageVO page = service.page(districts);
        assertEquals(4, page.total());
        assertEquals(2, page.totalPages());
        assertEquals(List.of("t3", "t5"), ids(page));

        TutoringQueryDTO category = new TutoringQueryDTO();
        category.setCategory("補習");
        assertEquals(Set.of("t1", "t3", "t5"),
                Set.copyOf(ids(service.page(category))));

        TutoringQueryDTO keyword = new TutoringQueryDTO();
        keyword.setKeyword("alpha");
        assertEquals(List.of("t1"), ids(service.page(keyword)));

        TutoringQueryDTO invalidSize = new TutoringQueryDTO();
        invalidSize.setSize(61);
        assertThrows(BusinessException.class, () -> service.page(invalidSize));

        TutoringQueryDTO invalidPage = new TutoringQueryDTO();
        invalidPage.setPage(-1);
        assertThrows(BusinessException.class, () -> service.page(invalidPage));
    }

    @Test
    void cardIsLightweightWithoutFeedbackVotes() throws Exception {
        TutoringQueryService service = datasetService();
        TutoringQueryDTO query = new TutoringQueryDTO();
        query.setDistricts(List.of("東區", "灣仔區"));
        query.setSize(60);
        TutoringPageVO page = service.page(query);
        TutoringCardVO t1 = page.items().get(0);
        assertTrue(t1.deepData());
        assertNotNull(t1.enrichment());
        assertEquals("HK$1,000–2,000", t1.enrichment().referenceFeeRange());
        assertEquals(List.of("數學", "英文"), t1.enrichment().coreSubjects());

        TutoringCardVO t2 = page.items().get(1);
        assertFalse(t2.deepData());
        assertNull(t2.enrichment());

        String json = objectMapper.writeValueAsString(t1);
        assertFalse(json.contains("feeRangeVotes"));
        assertFalse(json.contains("tagVotes"));
        assertFalse(json.contains("feedbackCount"));
        assertFalse(json.contains("studentReviewSummary"));
        assertFalse(json.contains("tutorBackgroundSummary"));
    }

    @Test
    void batchKeepsOrderSkipsMissingAndEnforcesLimit() {
        TutoringQueryService service = datasetService();
        List<TutoringVO> batch = service.batch(List.of("t3", "missing", "t1"));
        assertEquals(List.of("t3", "t1"),
                batch.stream().map(TutoringVO::getId).toList());
        assertEquals(Long.valueOf(7), batch.get(0).getFeedbackCount());
        assertNotNull(batch.get(1).getEnrichment());

        List<String> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            eleven.add("id" + i);
        }
        assertThrows(BusinessException.class, () -> service.batch(eleven));
        assertThrows(BusinessException.class, () -> service.batch(List.of()));
    }

    @Test
    void legacyPageKeepsClampAndFullFields() {
        TutoringQueryService service = datasetService();
        TutoringLegacyPageVO legacy = service.legacyPage("東區", null, null, -5, 200);
        assertEquals(3, legacy.total());
        assertEquals(0, legacy.page());
        assertEquals(100, legacy.size());
        assertEquals(3, legacy.items().size());
        assertEquals(Long.valueOf(7), legacy.items().get(0).getFeedbackCount());
        assertNotNull(legacy.items().get(0).getFeeRangeVotes());

        TutoringLegacyPageVO byCategory =
                service.legacyPage(null, null, "音樂", 0, 20);
        assertEquals(2, byCategory.total());

        assertNull(service.detail("missing"));
        assertEquals("t1", service.detail("t1").getId());
    }
}
