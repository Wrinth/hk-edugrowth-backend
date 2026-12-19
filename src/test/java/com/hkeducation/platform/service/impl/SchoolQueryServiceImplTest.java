package com.hkeducation.platform.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.model.dto.SchoolQueryDTO;
import com.hkeducation.platform.model.entity.SchoolEntity;
import com.hkeducation.platform.model.vo.SchoolCardVO;
import com.hkeducation.platform.model.vo.SchoolEnrichmentVO;
import com.hkeducation.platform.model.vo.SchoolMatchVO;
import com.hkeducation.platform.model.vo.SchoolMetaVO;
import com.hkeducation.platform.model.vo.SchoolPageVO;
import com.hkeducation.platform.model.vo.SchoolVO;
import com.hkeducation.platform.service.SchoolQueryService;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 學校查詢服務單元測試：篩選語義與前端 filterSchools 對齊、
 * 分頁／批量／配對／總覽／詳情統計／卡片輕量與回應大小量度。
 *
 * @author hk-education-platform team
 */
class SchoolQueryServiceImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private SchoolEntity school(String id, String nameZh, String level, String district) {
        SchoolEntity entity = new SchoolEntity();
        entity.setId(id);
        entity.setNameZh(nameZh);
        entity.setLevel(level);
        entity.setDistrict(district);
        entity.setAddressZh(district + "示範道 1 號");
        entity.setUpdatedAt("2026-12-19");
        entity.setSourceUrl("https://example.invalid/source");
        return entity;
    }

    private SchoolEnrichmentVO enrich(Object... pairs) {
        Map<String, Object> values = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.put((String) pairs[i], pairs[i + 1]);
        }
        try {
            RecordComponent[] components = SchoolEnrichmentVO.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = values.get(components[i].getName());
            }
            return SchoolEnrichmentVO.class.getDeclaredConstructor(types).newInstance(args);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private SchoolQueryService datasetService() {
        List<SchoolEntity> schools = new ArrayList<>();
        Map<String, SchoolEnrichmentVO> deep = new HashMap<>();

        SchoolEntity kg1 = school("kg1", "甲幼稚園", "kindergarten", "東區");
        kg1.setNameEn("Alpha Kindergarten");
        kg1.setCategory("幼稚園");
        kg1.setJoinsKindergartenEducationScheme(true);
        kg1.setTuitionHalfDayHkd(10000);
        kg1.setTuitionFullDayHkd(30000);
        kg1.setStudentTeacherRatio(8.0);
        kg1.setOfficialProfile(enrich("admissionDeadline", "教育局通用日程",
                "genericFields", List.of("admissionDeadline")));
        schools.add(kg1);

        SchoolEntity kg2 = school("kg2", "乙幼稚園暨幼兒中心", "kindergarten", "東區");
        kg2.setCategory("幼稚園暨幼兒中心");
        kg2.setJoinsKindergartenEducationScheme(false);
        kg2.setTuitionFullDayHkd(20000);
        kg2.setStudentTeacherRatio(6.0);
        schools.add(kg2);
        deep.put("kg2", enrich("phone", "28000002", "preNurseryAge", "滿 2 歲",
                "preNurseryQuota", "半日 24 個", "preNurseryTuitionHalfDay", 8000,
                "minedAt", "2026-12-19", "status", "active"));

        SchoolEntity kg3 = school("kg3", "丙幼稚園", "kindergarten", "灣仔區");
        kg3.setCategory("幼稚園");
        kg3.setJoinsKindergartenEducationScheme(true);
        kg3.setTuitionHalfDayHkd(5000);
        schools.add(kg3);

        SchoolEntity kg4 = school("kg4", "丁幼稚園", "kindergarten", "東區");
        kg4.setCategory("幼稚園");
        kg4.setJoinsKindergartenEducationScheme(true);
        kg4.setStudentTeacherRatio(10.0);
        schools.add(kg4);

        SchoolEntity pr1 = school("pr1", "戊小學", "primary", "東區");
        pr1.setSchoolNet("14");
        pr1.setFundingType("aided");
        pr1.setReligion("基督教");
        pr1.setGender("男女校");
        schools.add(pr1);
        deep.put("pr1", enrich("phone", "28000011", "email", "pr1@example.invalid",
                "admissionDeadline", "2026/27 學年 9 月 30 日截止",
                "admissionQuota", "小一 150 個學額",
                "admissionRequirements", "年滿 5 歲 8 個月",
                "openDayDate", "2026/27 學年 10 月 18 日",
                "tuitionYear", "2026/27", "throughTrainInfo", "直屬壬中學",
                "genericFields", List.of("admissionQuota"),
                "mission", "辦學宗旨長文", "facilities", "設施長文",
                "parentReviewSummary", "口碑長文", "motto", "校訓",
                "socialLinks", List.of("https://example.invalid/social"),
                "minedAt", "2026-12-19", "status", "active"));

        SchoolEntity pr2 = school("pr2", "己小學", "primary", "東區");
        pr2.setFundingType("private");
        pr2.setAnnualTuitionHkd(50000);
        pr2.setGender("男女校");
        schools.add(pr2);

        SchoolEntity pr3 = school("pr3", "庚小學", "primary", "灣仔區");
        pr3.setSchoolNet("12");
        pr3.setFundingType("government");
        pr3.setReligion("天主教");
        schools.add(pr3);

        SchoolEntity pr4 = school("pr4", "辛特殊學校", "primary", "東區");
        pr4.setSchoolNet("14");
        pr4.setFundingType("aided");
        pr4.setCategory("特殊學校");
        pr4.setReligion("基督教");
        schools.add(pr4);

        SchoolEntity se1 = school("se1", "壬中學", "secondary", "九龍城區");
        se1.setFundingType("aided");
        schools.add(se1);
        deep.put("se1", enrich("mediumOfInstruction", "英文教學（英中）",
                "bandReference", "Band 1（參考）",
                "admissionDeadline", "自行分配 1 月 16 日截止",
                "minedAt", "2026-12-19", "status", "active"));

        SchoolEntity se2 = school("se2", "癸中學", "secondary", "九龍城區");
        se2.setFundingType("private");
        se2.setAnnualTuitionHkd(60000);
        schools.add(se2);
        deep.put("se2", enrich("teachingLanguage", "中文為主，英文輔助",
                "bandReference", "2A", "admissionDeadline", "教育局通用日程",
                "genericFields", List.of("admissionDeadline"),
                "minedAt", "2026-12-19", "status", "active"));

        SchoolEntity se3 = school("se3", "子中學", "secondary", "九龍城區");
        se3.setFundingType("aided");
        schools.add(se3);
        deep.put("se3", enrich("bandReference", "組別3", "status", "active"));

        SchoolEntity se4 = school("se4", "丑中學", "secondary", "九龍城區");
        se4.setFundingType("aided");
        schools.add(se4);
        deep.put("se4", enrich("bandReference", "Band 1", "status", "closed"));

        SchoolEntity se5 = school("se5", "寅中學", "secondary", "九龍城區");
        se5.setFundingType("aided");
        schools.add(se5);

        return new SchoolQueryServiceImpl(() -> schools, deep::get);
    }

    private SchoolQueryDTO query() {
        SchoolQueryDTO query = new SchoolQueryDTO();
        query.setSize(50);
        return query;
    }

    private List<String> ids(SchoolPageVO page) {
        return page.items().stream().map(SchoolCardVO::id).toList();
    }

    @Test
    void sessionBudgetUsesSessionTuitionAndCountsExcludedUnknown() {
        SchoolQueryService service = datasetService();
        SchoolQueryDTO fullDay = query();
        fullDay.setLevel("kindergarten");
        fullDay.setSession("full-day");
        fullDay.setTuitionMax(25000);
        SchoolPageVO page = service.page(fullDay);
        assertEquals(List.of("kg2"), ids(page));
        assertEquals(2, page.excludedUnknownTuition());

        SchoolQueryDTO halfDay = query();
        halfDay.setLevel("kindergarten");
        halfDay.setSession("half-day");
        halfDay.setTuitionMax(10000);
        halfDay.setSort("tuition");
        SchoolPageVO halfPage = service.page(halfDay);
        assertEquals(List.of("kg3", "kg1"), ids(halfPage));
        assertEquals(2, halfPage.excludedUnknownTuition());

        SchoolQueryDTO includeUnknown = query();
        includeUnknown.setLevel("kindergarten");
        includeUnknown.setSession("full-day");
        includeUnknown.setTuitionMax(25000);
        includeUnknown.setIncludeUnknownTuition(true);
        SchoolPageVO included = service.page(includeUnknown);
        assertEquals(Set.of("kg2", "kg3", "kg4"), Set.copyOf(ids(included)));
        assertEquals(0, included.excludedUnknownTuition());
    }

    @Test
    void budgetWithoutSessionUsesMinimumAndFreeSchoolsAreZero() {
        SchoolQueryService service = datasetService();
        SchoolQueryDTO kindergarten = query();
        kindergarten.setLevel("kindergarten");
        kindergarten.setTuitionMax(10000);
        kindergarten.setSort("tuition");
        SchoolPageVO page = service.page(kindergarten);
        assertEquals(List.of("kg3", "kg1"), ids(page));
        assertEquals(1, page.excludedUnknownTuition());

        SchoolQueryDTO primary = query();
        primary.setLevel("primary");
        primary.setTuitionMax(0);
        SchoolPageVO primaryPage = service.page(primary);
        assertEquals(Set.of("pr1", "pr3", "pr4"), Set.copyOf(ids(primaryPage)));
        assertEquals(0, primaryPage.excludedUnknownTuition());
    }

    @Test
    void preNurserySchemeLanguageReligionAndKeywordFilters() {
        SchoolQueryService service = datasetService();

        SchoolQueryDTO preNursery = query();
        preNursery.setLevel("pre_nursery");
        assertEquals(List.of("kg2"), ids(service.page(preNursery)));

        SchoolQueryDTO hasPreNursery = query();
        hasPreNursery.setHasPreNursery(true);
        assertEquals(List.of("kg2"), ids(service.page(hasPreNursery)));

        SchoolQueryDTO scheme = query();
        scheme.setSchemeOnly(true);
        assertEquals(Set.of("kg1", "kg3", "kg4"), Set.copyOf(ids(service.page(scheme))));

        SchoolQueryDTO language = query();
        language.setLanguage("英中");
        assertEquals(List.of("se1"), ids(service.page(language)));

        SchoolQueryDTO teaching = query();
        teaching.setLanguage("中文為主");
        assertEquals(List.of("se2"), ids(service.page(teaching)));

        SchoolQueryDTO noReligion = query();
        noReligion.setLevel("primary");
        noReligion.setReligion("none");
        assertEquals(List.of("pr2"), ids(service.page(noReligion)));

        SchoolQueryDTO christian = query();
        christian.setReligion("基督教");
        assertEquals(Set.of("pr1", "pr4"), Set.copyOf(ids(service.page(christian))));

        SchoolQueryDTO keyword = query();
        keyword.setKeyword("alpha");
        assertEquals(List.of("kg1"), ids(service.page(keyword)));

        SchoolQueryDTO districts = query();
        districts.setLevel("primary");
        districts.setDistricts(List.of("東區", "灣仔區"));
        assertEquals(4, service.page(districts).total());
    }

    @Test
    void landmarkAndSchoolNetGroupingOrder() {
        SchoolQueryService service = datasetService();

        SchoolQueryDTO landmark = query();
        landmark.setLandmark("太古");
        assertEquals(Set.of("kg1", "kg2", "kg4", "pr1", "pr2", "pr4"),
                Set.copyOf(ids(service.page(landmark))));

        SchoolQueryDTO unknown = query();
        unknown.setLandmark("不存在地標");
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.page(unknown));
        assertEquals(ResultCode.PARAM_INVALID, exception.getResultCode());

        SchoolQueryDTO net = query();
        net.setSchoolNet("14");
        net.setNetDistrict("東區");
        assertEquals(List.of("pr1", "pr2", "pr4"), ids(service.page(net)));

        SchoolQueryDTO netOnly = query();
        netOnly.setSchoolNet("14");
        assertEquals(Set.of("pr1", "pr4"), Set.copyOf(ids(service.page(netOnly))));
    }

    @Test
    void sortingAndPaginationAndValidation() {
        SchoolQueryService service = datasetService();

        SchoolQueryDTO tuition = query();
        tuition.setLevel("kindergarten");
        tuition.setSort("tuition");
        assertEquals(List.of("kg3", "kg1", "kg2", "kg4"), ids(service.page(tuition)));

        SchoolQueryDTO ratio = query();
        ratio.setLevel("kindergarten");
        ratio.setSort("ratio");
        assertEquals(List.of("kg2", "kg1", "kg4", "kg3"), ids(service.page(ratio)));

        SchoolQueryDTO secondPage = query();
        secondPage.setLevel("kindergarten");
        secondPage.setSort("tuition");
        secondPage.setSize(2);
        secondPage.setPage(1);
        SchoolPageVO page = service.page(secondPage);
        assertEquals(4, page.total());
        assertEquals(2, page.totalPages());
        assertEquals(List.of("kg2", "kg4"), ids(page));

        secondPage.setPage(9);
        assertTrue(service.page(secondPage).items().isEmpty());
        assertEquals(4, service.page(secondPage).total());

        SchoolQueryDTO invalidSize = query();
        invalidSize.setSize(51);
        assertThrows(BusinessException.class, () -> service.page(invalidSize));

        SchoolQueryDTO invalidPage = query();
        invalidPage.setPage(-1);
        assertThrows(BusinessException.class, () -> service.page(invalidPage));

        SchoolQueryDTO invalidSort = query();
        invalidSort.setSort("distance");
        assertThrows(BusinessException.class, () -> service.page(invalidSort));

        SchoolQueryDTO invalidSession = query();
        invalidSession.setSession("morning");
        assertThrows(BusinessException.class, () -> service.page(invalidSession));

        SchoolQueryDTO invalidLevel = query();
        invalidLevel.setLevel("university");
        assertThrows(BusinessException.class, () -> service.page(invalidLevel));
    }

    @Test
    void batchKeepsOrderSkipsMissingAndEnforcesLimit() {
        SchoolQueryService service = datasetService();
        List<SchoolVO> batch = service.batch(List.of("se2", "missing", "kg1"));
        assertEquals(List.of("se2", "kg1"),
                batch.stream().map(SchoolVO::getId).toList());
        assertNotNull(batch.get(0).getEnrichment());
        assertNull(batch.get(0).getDetailStats());

        List<String> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            eleven.add("id" + i);
        }
        assertThrows(BusinessException.class, () -> service.batch(eleven));
        assertThrows(BusinessException.class, () -> service.batch(List.of()));
    }

    @Test
    void matchTiersCountsAndBandParsing() {
        SchoolQueryService service = datasetService();
        SchoolMatchVO match = service.match(List.of("九龍城區"), 2, 6);
        assertEquals(List.of("se1"),
                match.reach().stream().map(SchoolCardVO::id).toList());
        assertEquals(List.of("se2"),
                match.match().stream().map(SchoolCardVO::id).toList());
        assertEquals(List.of("se3"),
                match.safe().stream().map(SchoolCardVO::id).toList());
        assertEquals(List.of("se5"),
                match.unknown().stream().map(SchoolCardVO::id).toList());
        assertEquals(1, match.counts().reach());
        assertEquals("Band 1（參考）",
                match.reach().get(0).enrichment().bandReference());

        assertEquals(Integer.valueOf(1), SchoolQueryServiceImpl.parseBandRef("Band 1"));
        assertEquals(Integer.valueOf(2), SchoolQueryServiceImpl.parseBandRef("band2"));
        assertEquals(Integer.valueOf(3), SchoolQueryServiceImpl.parseBandRef("組別 3"));
        assertEquals(Integer.valueOf(1), SchoolQueryServiceImpl.parseBandRef("1A"));
        assertEquals(Integer.valueOf(2), SchoolQueryServiceImpl.parseBandRef("2b"));
        assertEquals(Integer.valueOf(3), SchoolQueryServiceImpl.parseBandRef("3"));
        assertNull(SchoolQueryServiceImpl.parseBandRef("第一組別"));
        assertNull(SchoolQueryServiceImpl.parseBandRef("Band 4"));
        assertNull(SchoolQueryServiceImpl.parseBandRef("12"));
        assertNull(SchoolQueryServiceImpl.parseBandRef(null));

        assertThrows(BusinessException.class,
                () -> service.match(List.of("九龍城區"), 4, 6));
        assertThrows(BusinessException.class,
                () -> service.match(List.of("九龍城區"), 2, 21));
        assertEquals(0, service.match(List.of(), 2, 6).counts().unknown());
    }

    @Test
    void metaAndCountConsistencyAndCompleteness() {
        SchoolQueryService service = datasetService();
        SchoolMetaVO meta = service.meta();
        assertEquals(13, meta.totalSchools());
        assertEquals(6, meta.deepCount());
        assertEquals(1, meta.completeCount());
        assertEquals(4L, meta.byLevel().get("kindergarten"));
        assertEquals(5L, meta.byLevel().get("secondary"));
        assertEquals(6L, meta.byDistrict().get("東區"));
        assertEquals(2L, meta.bySchoolNet().get("14"));
        assertEquals(2, meta.coverage().get("admissionDeadline").generic());
        assertEquals(2, meta.coverage().get("admissionDeadline").schoolBased());
        assertEquals(13, meta.coverage().get("admissionDeadline").total());
        assertEquals(1, meta.coverage().get("openDayDate").schoolBased());

        SchoolQueryDTO primary = query();
        primary.setLevel("primary");
        primary.setTuitionMax(0);
        assertEquals(service.page(primary).total(), service.count(primary).total());
        assertEquals(service.page(primary).excludedUnknownTuition(),
                service.count(primary).excludedUnknownTuition());

        SchoolQueryDTO pr1Query = query();
        pr1Query.setKeyword("戊小學");
        SchoolCardVO.Completeness completeness =
                service.page(pr1Query).items().get(0).completeness();
        assertEquals(8, completeness.done());
        assertEquals(8, completeness.total());
        assertEquals(1, completeness.generic());
        assertEquals(7, completeness.schoolBased());
        assertTrue(completeness.complete());

        SchoolQueryDTO kg2Query = query();
        kg2Query.setKeyword("乙幼稚園");
        SchoolCardVO.Completeness kg2Completeness =
                service.page(kg2Query).items().get(0).completeness();
        assertEquals(10, kg2Completeness.total());
        assertEquals(4, kg2Completeness.done());
    }

    @Test
    void detailStatsAlignWithFrontend() {
        List<SchoolEntity> schools = new ArrayList<>();
        Map<String, SchoolEnrichmentVO> deep = new HashMap<>();
        for (int i = 1; i <= 12; i++) {
            String id = "s" + i;
            SchoolEntity entity = school(id, "中學" + i, "secondary", "沙田區");
            entity.setFundingType("private");
            entity.setAnnualTuitionHkd(i * 10000);
            schools.add(entity);
            deep.put(id, enrich(
                    "teacherQualificationStats", "學士100%、教育文憑" + (40 + i) + "%",
                    "teacherExperienceStats", "0-4年30%、10年以上70%",
                    "teacherCountNum", i * 10,
                    "classCounts", "中一4、中二4、中三" + i,
                    "status", "active"));
        }
        SchoolQueryService service = new SchoolQueryServiceImpl(() -> schools, deep::get);
        SchoolVO detail = service.detail("s6");
        assertNotNull(detail);
        assertEquals(Integer.valueOf(50), detail.getDetailStats().tuitionPercentile());
        assertEquals(12, detail.getDetailStats().tuitionPeers());
        assertEquals(100, detail.getDetailStats().qualificationAverages()
                .get("學士").avg());
        assertEquals(12, detail.getDetailStats().qualificationAverages()
                .get("學士").n());
        assertEquals(47, detail.getDetailStats().qualificationAverages()
                .get("教育文憑").avg());
        assertEquals(30, detail.getDetailStats().experienceAverages()
                .get("0-4年").avg());
        assertEquals(Integer.valueOf(42),
                detail.getDetailStats().teacherCountPercentile());
        assertEquals(12, detail.getDetailStats().teacherCountSample());
        assertEquals(Integer.valueOf(42),
                detail.getDetailStats().classTotalPercentile());
        assertEquals(12, detail.getDetailStats().classTotalSample());
        assertNull(service.detail("missing"));

        SchoolVO freeDetail = datasetService().detail("pr1");
        assertNull(freeDetail.getDetailStats().tuitionPercentile());
        assertEquals(1, freeDetail.getDetailStats().tuitionPeers());
    }

    @Test
    void cardSerializationExcludesLongTextFields() throws Exception {
        SchoolQueryService service = datasetService();
        SchoolQueryDTO query = query();
        query.setKeyword("戊小學");
        String cardJson = objectMapper.writeValueAsString(service.page(query).items().get(0));
        assertFalse(cardJson.contains("\"mission\""));
        assertFalse(cardJson.contains("\"facilities\""));
        assertFalse(cardJson.contains("\"parentReviewSummary\""));
        assertFalse(cardJson.contains("\"socialLinks\""));
        assertFalse(cardJson.contains("\"motto\""));
        assertFalse(cardJson.contains("\"longitude\""));
        assertFalse(cardJson.contains("\"source\":"));
        assertFalse(cardJson.contains("\"detailStats\""));
        assertTrue(cardJson.contains("completeness"));
        assertTrue(cardJson.contains("28000011"));

        String detailJson = objectMapper.writeValueAsString(service.detail("pr1"));
        assertTrue(detailJson.contains("detailStats"));
        assertTrue(detailJson.contains("\"mission\""));

        String batchJson = objectMapper.writeValueAsString(
                service.batch(List.of("pr1")));
        assertFalse(batchJson.contains("\"detailStats\""));
    }

    @Test
    void measurePageResponseSizeWithSeedData() throws Exception {
        Map<String, SchoolEnrichmentVO> seed;
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("enrichment/school-enrichment.json")) {
            assertNotNull(input);
            seed = objectMapper.readValue(input,
                    new TypeReference<Map<String, SchoolEnrichmentVO>>() {
                    });
        }
        List<SchoolEntity> schools = new ArrayList<>();
        int index = 0;
        for (String id : seed.keySet()) {
            SchoolEntity entity = school(id, "種子學校" + index, "primary", "東區");
            entity.setNameEn("Seed School " + index);
            entity.setFundingType("aided");
            entity.setSchoolNet("14");
            entity.setStudentTeacherRatio(12.5);
            schools.add(entity);
            index++;
        }
        SchoolQueryService service = new SchoolQueryServiceImpl(() -> schools, seed::get);
        SchoolQueryDTO query = new SchoolQueryDTO();
        query.setPage(0);
        query.setSize(20);
        byte[] pageJson = objectMapper.writeValueAsBytes(
                Result.success(service.page(query)));
        byte[] fullJson = objectMapper.writeValueAsBytes(
                Result.success(service.listAll()));
        int pageGzip = gzipSize(pageJson);
        int fullGzip = gzipSize(fullJson);
        System.out.println("MEASURE seedSchools=" + schools.size()
                + " page20JsonBytes=" + pageJson.length
                + " page20GzipBytes=" + pageGzip
                + " fullSeedJsonBytes=" + fullJson.length
                + " fullSeedGzipBytes=" + fullGzip);
        assertTrue(pageGzip < 30000, "page20 gzip too large: " + pageGzip);
        assertTrue(pageJson.length * 5 < fullJson.length);
        assertEquals(20, service.page(query).items().size());
        assertEquals(schools.size(), service.page(query).total());
    }

    private int gzipSize(byte[] bytes) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
            gzip.write(bytes);
        }
        return output.size();
    }
}
