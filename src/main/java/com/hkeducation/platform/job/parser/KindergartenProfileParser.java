package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.common.enums.DataSourceEnum;
import com.hkeducation.platform.common.enums.StageEnum;
import com.hkeducation.platform.model.entity.SchoolEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 教育局「幼稚園及幼稚園暨幼兒中心概覽」解析器（KGP CSV，^ 分隔）。
 *
 * <p>提供是否參加幼稚園教育計劃、半日／全日全年學費與師生比例，
 * 以校名與主數據合併；未公開數值以 null 表示。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class KindergartenProfileParser implements DataParserStrategy {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(KindergartenProfileParser.class);

    @Override
    public DataSourceEnum source() {
        return DataSourceEnum.EDB;
    }

    @Override
    public List<SchoolEntity> parse(InputStream inputStream) throws IOException {
        List<Map<String, String>> rows = CsvSupport.readRows(inputStream, '^');
        List<SchoolEntity> schools = new ArrayList<>();
        for (Map<String, String> row : rows) {
            String nameZh = CsvSupport.blankToNull(row.get("學校名稱"));
            if (nameZh == null) {
                continue;
            }
            SchoolEntity school = new SchoolEntity();
            school.setId(CsvSupport.blankToNull(row.get("學校編號")));
            school.setNameZh(nameZh);
            school.setLevel(StageEnum.KINDERGARTEN.getCode());
            school.setDistrict(CsvSupport.blankToNull(row.get("地區")));
            String scheme = CsvSupport.blankToNull(row.get("參加幼稚園教育計劃"));
            school.setJoinsKindergartenEducationScheme(
                    scheme == null ? null : "有參加".equals(scheme));
            school.setTuitionHalfDayHkd(
                    CsvSupport.parseMoneyOrNull(row.get("收費水平全年_半日")));
            school.setTuitionFullDayHkd(
                    CsvSupport.parseMoneyOrNull(row.get("收費水平全年_全日")));
            school.setAnnualTuitionHkd(school.getTuitionHalfDayHkd());
            Double ratio = CsvSupport.parseRatioOrNull(row.get("上午時段師生比例"));
            if (ratio == null) {
                ratio = CsvSupport.parseRatioOrNull(row.get("下午時段師生比例"));
            }
            school.setStudentTeacherRatio(ratio);
            school.setSource(DataSourceEnum.EDB.getCode());
            school.setUpdatedAt(LocalDate.now().toString());
            schools.add(school);
        }
        LOGGER.info("Kindergarten profile parsed, rows={}", schools.size());
        return schools;
    }
}
