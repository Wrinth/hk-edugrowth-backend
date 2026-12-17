package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.job.SchoolDataMergeService;
import com.hkeducation.platform.model.entity.SchoolEntity;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 官方公開數據解析器測試（表頭格式取自真實數據集，校名為虛構）。
 *
 * @author hk-education-platform team
 */
class OfficialDataParserTest {

    @Test
    void locationParserMapsOfficialColumns() throws Exception {
        String csv = "\uFEFFSCHOOL NO.,ENGLISH CATEGORY,中文類別,ENGLISH NAME,中文名稱,"
                + "ENGLISH ADDRESS,中文地址,LONGITUDE,經度,LATITUDE,緯度,EASTING,坐標東,"
                + "NORTHING,坐標北,STUDENTS GENDER,就讀學生性別,SESSION,學校授課時間,"
                + "DISTRICT,分區,FINANCE TYPE,資助種類,SCHOOL LEVEL,學校類型,TELEPHONE,"
                + "聯絡電話,FAX NUMBER,傳真號碼,WEBSITE,網頁,RELIGION,宗教\n"
                + "511161000001,Kindergartens,幼稚園,DEMO KG,示範幼稚園,ADDR,沙田地址,"
                + "114.2,114.2,22.3,22.3,1,1,2,2,CO-ED,男女,WHOLE DAY,全日,"
                + "SHA TIN,沙田區,PRIVATE,私立,KINDERGARTEN,幼稚園,12345678,12345678,"
                + "12345679,12345679,N.A.,N.A.,NOT APPLICABLE,不適用\n";
        List<SchoolEntity> schools = new EdbSchoolLocationParser()
                .parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        assertEquals(1, schools.size());
        SchoolEntity school = schools.get(0);
        assertEquals("kindergarten", school.getLevel());
        assertEquals("private", school.getFundingType());
        assertEquals("沙田區", school.getDistrict());
        assertNull(school.getWebsite());
        assertNull(school.getReligion());
    }

    @Test
    void kindergartenProfileParsesSchemeTuitionAndRatio() throws Exception {
        String csv = "學校編號^校址編號^學校名稱^地區^參加幼稚園教育計劃^"
                + "收費水平全年_半日^收費水平全年_全日^上午時段師生比例^下午時段師生比例\n"
                + "123456^0001^示範幼稚園^沙田區^有參加^0^12500^1:7.9^-\n"
                + "^^^^^^^^\n";
        List<SchoolEntity> schools = new KindergartenProfileParser()
                .parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        assertEquals(1, schools.size());
        SchoolEntity school = schools.get(0);
        assertTrue(school.getJoinsKindergartenEducationScheme());
        assertEquals(0, school.getTuitionHalfDayHkd());
        assertEquals(12500, school.getTuitionFullDayHkd());
        assertEquals(7.9, school.getStudentTeacherRatio());
    }

    @Test
    void primaryAndSecondaryProfilesParseNetAndTuition() throws Exception {
        String primaryCsv = "區域,學校名稱,小一學校網,學費\n"
                + "沙田區,示範小學,91,-\n"
                + "沙田區,示範直資小學,91,\"$32000 （分10期繳交）\"\n";
        List<SchoolEntity> primaries = new PrimaryProfileParser()
                .parse(new ByteArrayInputStream(primaryCsv.getBytes(StandardCharsets.UTF_8)));
        assertEquals("91", primaries.get(0).getSchoolNet());
        assertNull(primaries.get(0).getAnnualTuitionHkd());
        assertEquals(32000, primaries.get(1).getAnnualTuitionHkd());

        String secondaryCsv = "區域,學校名稱,2025_2026學年學費S1,2025_2026學年學費S2\n"
                + "沙田區,示範中學,\"$42000\",\"$42000\"\n";
        List<SchoolEntity> secondaries = new SecondaryProfileParser()
                .parse(new ByteArrayInputStream(secondaryCsv.getBytes(StandardCharsets.UTF_8)));
        assertEquals(42000, secondaries.get(0).getAnnualTuitionHkd());
    }

    @Test
    void mergeFillsMissingFieldsByNormalizedName() {
        SchoolEntity base = new SchoolEntity();
        base.setId("1");
        base.setNameZh("示範 幼稚園");
        SchoolEntity enrichment = new SchoolEntity();
        enrichment.setNameZh("示範幼稚園");
        enrichment.setJoinsKindergartenEducationScheme(Boolean.TRUE);
        enrichment.setTuitionHalfDayHkd(0);
        int matched = new SchoolDataMergeService()
                .mergeEnrichment(List.of(base), List.of(enrichment));
        assertEquals(1, matched);
        assertTrue(base.getJoinsKindergartenEducationScheme());
        assertEquals(0, base.getTuitionHalfDayHkd());
    }
}
