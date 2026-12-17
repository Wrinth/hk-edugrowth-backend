package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.model.entity.TutoringEntity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 教育局持牌補習社名單解析器測試。
 */
class EdbTutoringParserTest {

    private static final String SAMPLE_HTML =
            "<a class=\"link_with_underline link_wb\" "
                    + "href=\"schoolinfo.aspx?langno=2&scrn=584487000192&type=\">\n"
                    + "611教育中心 [下午]<br />611 EDUCATION CENTRE[PM]\n</a><br />"
                    + "<div class=\"table_text_mobile_app\">新界荃灣區德士古道36號</div>"
                    + "<a class=\"link_with_underline link_wb\" "
                    + "href=\"schoolinfo.aspx?langno=2&scrn=584487000194\">"
                    + "611教育中心 [夜校]<br />611 EDUCATION CENTRE[EVENING]</a>"
                    + "<div class=\"table_text_mobile_app\">新界荃灣區德士古道36號</div>";

    @Test
    void shouldMergeSessionsAndExtractDistrict() {
        List<TutoringEntity> result = new EdbTutoringParser()
                .parse(SAMPLE_HTML, "https://example.test/list");
        assertEquals(1, result.size());
        TutoringEntity entity = result.get(0);
        assertEquals("611教育中心", entity.getNameZh());
        assertEquals("荃灣區", entity.getDistrict());
        assertEquals("584487", entity.getRegistrationNo());
        assertTrue(entity.getSession().contains("下午"));
        assertTrue(entity.getSession().contains("夜校"));
        assertTrue(entity.getCourseCategories().contains("補習"));
    }
}
