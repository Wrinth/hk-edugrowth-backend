package com.hkeducation.platform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.common.exception.GlobalExceptionHandler;
import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.job.store.PublicDataStore;
import com.hkeducation.platform.job.store.TutoringStore;
import com.hkeducation.platform.model.entity.SchoolEntity;
import com.hkeducation.platform.model.entity.TutoringEntity;
import com.hkeducation.platform.service.impl.SchoolQueryServiceImpl;
import com.hkeducation.platform.service.impl.TutoringQueryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 公共查詢接口路由測試：具體路徑優先於 /{id}、快取標頭與參數校驗。
 *
 * @author hk-education-platform team
 */
class PublicQueryControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        AppProperties properties = new AppProperties();
        properties.getDataSync().setOutputPath("target/test-data/schools.json");
        properties.getDataSync()
                .setTutoringFeedbackPath("target/test-data/tutoring-feedback.json");

        PublicDataStore publicDataStore = new PublicDataStore(properties, objectMapper);
        publicDataStore.publish(List.of(
                school("pr1", "戊小學", "primary", "東區"),
                school("se1", "壬中學", "secondary", "九龍城區")));
        TutoringStore tutoringStore = new TutoringStore(properties, objectMapper);
        tutoringStore.publish(List.of(tutoring("t1", "甲補習社", "東區")));
        EnrichmentStore enrichmentStore = new EnrichmentStore(objectMapper, properties);

        mockMvc = MockMvcBuilders.standaloneSetup(
                        new PublicDataController(
                                new SchoolQueryServiceImpl(publicDataStore, enrichmentStore),
                                objectMapper),
                        new TutoringController(
                                new TutoringQueryServiceImpl(tutoringStore, enrichmentStore)),
                        new LandmarkController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private SchoolEntity school(String id, String nameZh, String level, String district) {
        SchoolEntity entity = new SchoolEntity();
        entity.setId(id);
        entity.setNameZh(nameZh);
        entity.setLevel(level);
        entity.setDistrict(district);
        entity.setFundingType("aided");
        return entity;
    }

    private TutoringEntity tutoring(String id, String nameZh, String district) {
        TutoringEntity entity = new TutoringEntity();
        entity.setId(id);
        entity.setNameZh(nameZh);
        entity.setDistrict(district);
        entity.setCourseCategories(List.of("補習"));
        return entity;
    }

    @Test
    void schoolSpecificRoutesWinOverIdRoute() throws Exception {
        mockMvc.perform(get("/api/v1/public/schools/page").param("level", "primary"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,
                        containsString("max-age=300")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,
                        containsString("stale-while-revalidate=86400")))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value("pr1"))
                .andExpect(jsonPath("$.data.excludedUnknownTuition").value(0));

        mockMvc.perform(get("/api/v1/public/schools/meta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSchools").value(2))
                .andExpect(jsonPath("$.data.byLevel.primary").value(1));

        mockMvc.perform(get("/api/v1/public/schools/count")
                        .param("level", "secondary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(get("/api/v1/public/schools/batch")
                        .param("ids", "se1,missing,pr1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value("se1"));

        mockMvc.perform(get("/api/v1/public/schools/match")
                        .param("districts", "九龍城區").param("band", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.counts.unknown").value(1));

        mockMvc.perform(get("/api/v1/public/schools/pr1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("pr1"))
                .andExpect(jsonPath("$.data.detailStats.tuitionPeers").value(0));

        mockMvc.perform(get("/api/v1/public/schools/missing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void invalidParametersReturnParamInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/public/schools/page").param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        mockMvc.perform(get("/api/v1/public/schools/page").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        mockMvc.perform(get("/api/v1/public/schools/match"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        mockMvc.perform(get("/api/v1/public/schools/batch")
                        .param("ids", "1,2,3,4,5,6,7,8,9,10,11"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    @Test
    void tutoringRoutesAndLegacyCompatibility() throws Exception {
        mockMvc.perform(get("/api/v1/public/tutoring/page")
                        .param("districts", "東區,灣仔區"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,
                        containsString("max-age=300")))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value("t1"))
                .andExpect(jsonPath("$.data.items[0].feedbackCount").doesNotExist());

        mockMvc.perform(get("/api/v1/public/tutoring/batch").param("ids", "t1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("t1"))
                .andExpect(jsonPath("$.data[0].feedbackCount").value(0));

        mockMvc.perform(get("/api/v1/public/tutoring").param("district", "東區"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].feedbackCount").value(0))
                .andExpect(jsonPath("$.data.totalPages").doesNotExist());

        mockMvc.perform(get("/api/v1/public/tutoring/t1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("t1"));

        mockMvc.perform(get("/api/v1/public/landmarks").param("keyword", "太古"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}
