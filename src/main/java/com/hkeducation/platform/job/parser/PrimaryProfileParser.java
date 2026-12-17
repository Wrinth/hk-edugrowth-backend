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
 * 家校會「小學概覽」解析器（PSP CSV，資料一線通每年更新）。
 *
 * <p>提供小一學校網與學費，以校名與主數據合併；
 * 學費為 "-" 的資助／官立小學視為未公開（null），不以 0 冒充。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class PrimaryProfileParser implements DataParserStrategy {

    private static final Logger LOGGER = LoggerFactory.getLogger(PrimaryProfileParser.class);

    @Override
    public DataSourceEnum source() {
        return DataSourceEnum.CHSC;
    }

    @Override
    public List<SchoolEntity> parse(InputStream inputStream) throws IOException {
        List<Map<String, String>> rows = CsvSupport.readRows(inputStream, ',');
        List<SchoolEntity> schools = new ArrayList<>();
        for (Map<String, String> row : rows) {
            String nameZh = CsvSupport.blankToNull(row.get("學校名稱"));
            if (nameZh == null) {
                continue;
            }
            SchoolEntity school = new SchoolEntity();
            school.setNameZh(nameZh);
            school.setLevel(StageEnum.PRIMARY.getCode());
            school.setDistrict(CsvSupport.blankToNull(row.get("區域")));
            school.setSchoolNet(CsvSupport.blankToNull(row.get("小一學校網")));
            school.setAnnualTuitionHkd(CsvSupport.parseMoneyOrNull(row.get("學費")));
            school.setSource(DataSourceEnum.CHSC.getCode());
            school.setUpdatedAt(LocalDate.now().toString());
            schools.add(school);
        }
        LOGGER.info("Primary school profile parsed, rows={}", schools.size());
        return schools;
    }
}
