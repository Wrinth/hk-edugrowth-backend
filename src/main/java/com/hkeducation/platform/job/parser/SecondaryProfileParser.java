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
 * 家校會「中學概覽」解析器（SSP CSV，資料一線通每年更新）。
 *
 * <p>提供各級學費（以中一學費為代表值），以校名與主數據合併；
 * 學費為 "-" 的資助／官立中學視為未公開（null）。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class SecondaryProfileParser implements DataParserStrategy {

    private static final Logger LOGGER = LoggerFactory.getLogger(SecondaryProfileParser.class);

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
            school.setLevel(StageEnum.SECONDARY.getCode());
            school.setDistrict(CsvSupport.blankToNull(row.get("區域")));
            school.setAnnualTuitionHkd(parseFirstTuition(row));
            school.setSource(DataSourceEnum.CHSC.getCode());
            school.setUpdatedAt(LocalDate.now().toString());
            schools.add(school);
        }
        LOGGER.info("Secondary school profile parsed, rows={}", schools.size());
        return schools;
    }

    private Integer parseFirstTuition(Map<String, String> row) {
        for (Map.Entry<String, String> entry : row.entrySet()) {
            if (entry.getKey().contains("學費S1")) {
                return CsvSupport.parseMoneyOrNull(entry.getValue());
            }
        }
        return null;
    }
}
