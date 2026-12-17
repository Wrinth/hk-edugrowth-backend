package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.model.entity.SchoolEntity;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 教育局學校數據解析器單元測試。
 *
 * @author hk-education-platform team
 */
class EdbSchoolDataParserTest {

    private final EdbSchoolDataParser parser = new EdbSchoolDataParser();

    @Test
    void shouldParseValidRowsAndSkipInvalidRows() throws IOException {
        String csv = """
                學校編號,學校名稱,學校級別,地區,校網,資助類別,每年學費,師生比
                SCH001,薄荷示範小學,小學,沙田區,91,資助,0,12.4
                SCH002,薄荷幼稚園,幼稚園,沙田區,,非牟利,,11.0
                BAD001,,小學,沙田區,91,資助,0,12.0
                BAD002,未知級別學校,大學,沙田區,,私立,1000,10.0
                """;
        List<SchoolEntity> schools = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals(2, schools.size());
        SchoolEntity primary = schools.get(0);
        assertEquals("primary", primary.getLevel());
        assertEquals("91", primary.getSchoolNet());
        assertEquals("aided", primary.getFundingType());
        assertEquals(0, primary.getAnnualTuitionHkd());

        SchoolEntity kindergarten = schools.get(1);
        assertEquals("kindergarten", kindergarten.getLevel());
        assertNull(kindergarten.getSchoolNet());
        // 未公開學費必須為 null，禁止以 0 冒充未知
        assertNull(kindergarten.getAnnualTuitionHkd());
        assertEquals(11.0, kindergarten.getStudentTeacherRatio());
    }

    @Test
    void shouldHandleQuotedCommasInSchoolName() throws IOException {
        String csv = """
                學校編號,學校名稱,學校級別,地區,校網,資助類別,每年學費,師生比
                SCH003,"示範學校, 分校",中學,中西區,,直資,"42,000",10.8
                """;
        List<SchoolEntity> schools = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals(1, schools.size());
        assertEquals("示範學校, 分校", schools.get(0).getNameZh());
        assertEquals(42000, schools.get(0).getAnnualTuitionHkd());
    }

    @Test
    void shouldReturnEmptyListForHeaderOnly() throws IOException {
        String csv = "學校編號,學校名稱,學校級別,地區,校網,資助類別,每年學費,師生比\n";
        List<SchoolEntity> schools = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        assertEquals(0, schools.size());
    }
}
