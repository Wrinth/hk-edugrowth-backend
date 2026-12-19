package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.model.entity.SchoolEntity;
import com.hkeducation.platform.model.vo.SchoolEnrichmentVO;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * v2.7.0 批量官方欄位覆蓋測試：概覽解析器須填電話／電郵／截止／名額／
 * 學費年份／N 班欄位，深度種子覆蓋官方值、官方填補缺口。
 *
 * @author hk-education-platform team
 */
class OfficialProfileCoverageTest {

    @Test
    void kindergartenProfileFillsContactDeadlineAndPreNursery() throws Exception {
        String csv = "學校編號^學校名稱^地區^參加幼稚園教育計劃^電話^電郵^校長姓名^創校年份^"
                + "學校網址^已使用課室的總容額^提供2-3歲幼兒服務^收錄2-3歲級別兒童人數^"
                + "收費水平全年_半日^收費水平全年_全日\n"
                + "123^示範幼稚園^沙田區^有參加^26000000^demo@example.edu.hk^陳校長^1990^"
                + "https://example.edu.hk^120^有^24^0^20000\n";
        List<SchoolEntity> schools = new KindergartenProfileParser()
                .parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        SchoolEnrichmentVO profile = schools.get(0).getOfficialProfile();
        assertNotNull(profile);
        assertEquals("26000000", profile.phone());
        assertEquals("demo@example.edu.hk", profile.email());
        assertEquals("2026/27", profile.tuitionYear());
        assertTrue(profile.admissionDeadline().contains("統一註冊日期"));
        assertTrue(profile.admissionQuota().contains("120"));
        assertEquals("2 至 3 歲（幼兒班 PN）", profile.preNurseryAge());
        assertTrue(profile.preNurseryQuota().contains("24"));
    }

    @Test
    void primaryProfileFillsThroughTrainAndOfficialDates() throws Exception {
        String csv = "區域,學校名稱,小一學校網,學校電話,學校電郵,學校類別1,創校年份,校訓,"
                + "學校佔地面積,教學語言,直屬中學,學費,本學年小一班數\n"
                + "沙田區,示範小學,91,26000001,p@example.edu.hk,資助,1980,勤樸,5000,中文,"
                + "示範中學,-,4\n";
        List<SchoolEntity> schools = new PrimaryProfileParser()
                .parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        SchoolEnrichmentVO profile = schools.get(0).getOfficialProfile();
        assertEquals("26000001", profile.phone());
        assertTrue(profile.throughTrainInfo().contains("直屬中學：示範中學"));
        assertTrue(profile.admissionDeadline().contains("自行分配學位"));
        assertTrue(profile.admissionQuota().contains("小一共 4 班"));
        assertTrue(profile.campusArea().contains("5000"));
        assertEquals("2025/26", profile.tuitionYear());
    }

    @Test
    void secondaryProfileFillsRequirementsAndOfficialDates() throws Exception {
        String csv = "區域,學校名稱,學校電話,學校電郵,學校類別,中一入學,本學年中一班數,"
                + "2025_2026學年學費S1\n"
                + "沙田區,示範中學,26000002,s@example.edu.hk,資助,學業成績50%、面試50%,5,-\n";
        List<SchoolEntity> schools = new SecondaryProfileParser()
                .parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        SchoolEnrichmentVO profile = schools.get(0).getOfficialProfile();
        assertEquals("26000002", profile.phone());
        assertTrue(profile.admissionRequirements().contains("面試50%"));
        assertTrue(profile.admissionDeadline().contains("2027 年 1 月 4 至 18 日"));
        assertTrue(profile.admissionQuota().contains("中一共 5 班"));
    }

    @Test
    void deepSeedOverridesOfficialAndOfficialFillsGaps() {
        SchoolEnrichmentVO official = ProfileSupport.build(profileWithPhoneAndEmail());
        java.util.Map<String, Object> deepMap = ProfileSupport.collector();
        ProfileSupport.put(deepMap, "phone", "99999999");
        ProfileSupport.put(deepMap, "openDayDate", "2026/27 開放日 2026-11-14");
        SchoolEnrichmentVO merged = EnrichmentStore.mergeProfiles(
                official, ProfileSupport.build(deepMap));
        assertEquals("99999999", merged.phone());
        assertEquals("demo@example.edu.hk", merged.email());
        assertTrue(merged.openDayDate().contains("2026-11-14"));
        assertNull(EnrichmentStore.mergeProfiles(null, null));
    }

    @Test
    void genericFieldsMarkedAndSeedOverrideRemovesMark() throws Exception {
        String csv = "區域,學校名稱,小一學校網,學校電話,學校類別1,本學年小一班數\n"
                + "沙田區,示範小學,91,26000001,資助,4\n";
        SchoolEnrichmentVO official = new PrimaryProfileParser()
                .parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)))
                .get(0).getOfficialProfile();
        // 通用日程／班數／通用要求須標 genericFields
        assertTrue(official.genericFields().contains("admissionDeadline"));
        assertTrue(official.genericFields().contains("admissionQuota"));
        assertTrue(official.genericFields().contains("admissionRequirements"));
        // 種子校本截止覆蓋後除標；未覆蓋的名額保留通用標記
        java.util.Map<String, Object> deepMap = ProfileSupport.collector();
        ProfileSupport.put(deepMap, "admissionDeadline", "校本截止 2026-10-31（校方公布）");
        SchoolEnrichmentVO merged = EnrichmentStore.mergeProfiles(
                official, ProfileSupport.build(deepMap));
        assertTrue(merged.admissionDeadline().contains("校本截止"));
        assertTrue(!merged.genericFields().contains("admissionDeadline"));
        assertTrue(merged.genericFields().contains("admissionQuota"));
    }

    private java.util.Map<String, Object> profileWithPhoneAndEmail() {
        java.util.Map<String, Object> map = ProfileSupport.collector();
        ProfileSupport.put(map, "phone", "26000000");
        ProfileSupport.put(map, "email", "demo@example.edu.hk");
        return map;
    }
}
