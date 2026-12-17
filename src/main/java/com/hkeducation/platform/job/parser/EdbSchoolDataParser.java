package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.common.enums.DataSourceEnum;
import com.hkeducation.platform.common.enums.StageEnum;
import com.hkeducation.platform.model.entity.SchoolEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 香港教育局公開學校數據解析器（CSV 格式示範實現）。
 *
 * <p>預期表頭：學校編號,學校名稱,學校級別,地區,校網,資助類別,每年學費,師生比。
 * 正式對接 DATA.GOV.HK／EDB 開放數據時，按官方最新字段調整映射即可，
 * 定時任務與發布流程無需改動。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class EdbSchoolDataParser implements DataParserStrategy {

    private static final Logger LOGGER = LoggerFactory.getLogger(EdbSchoolDataParser.class);

    /** 預期欄位數量。 */
    private static final int EXPECTED_COLUMNS = 8;

    /** 中文級別到 StageEnum 編碼的映射。 */
    private static final Map<String, String> LEVEL_MAPPING = Map.of(
            "學前班", StageEnum.PRE_NURSERY.getCode(),
            "幼稚園", StageEnum.KINDERGARTEN.getCode(),
            "小學", StageEnum.PRIMARY.getCode(),
            "中學", StageEnum.SECONDARY.getCode());

    /** 中文資助類別到編碼的映射。 */
    private static final Map<String, String> FUNDING_MAPPING = Map.of(
            "資助", "aided",
            "官立", "government",
            "直資", "dss",
            "私立", "private",
            "非牟利", "non-profit");

    @Override
    public DataSourceEnum source() {
        return DataSourceEnum.EDB;
    }

    @Override
    public List<SchoolEntity> parse(InputStream inputStream) throws IOException {
        List<SchoolEntity> schools = new ArrayList<>();
        int skippedRows = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) {
                return schools;
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                SchoolEntity school = parseLine(line);
                if (school == null) {
                    skippedRows++;
                } else {
                    schools.add(school);
                }
            }
        }
        LOGGER.info("EDB school data parsed, valid={}, skipped={}", schools.size(), skippedRows);
        return schools;
    }

    private SchoolEntity parseLine(String line) {
        List<String> columns = splitCsvLine(line);
        if (columns.size() < EXPECTED_COLUMNS) {
            return null;
        }
        String id = columns.get(0).trim();
        String nameZh = columns.get(1).trim();
        String level = LEVEL_MAPPING.get(columns.get(2).trim());
        if (id.isEmpty() || nameZh.isEmpty() || level == null) {
            return null;
        }
        SchoolEntity school = new SchoolEntity();
        school.setId(id);
        school.setNameZh(nameZh);
        school.setLevel(level);
        school.setDistrict(blankToNull(columns.get(3)));
        school.setSchoolNet(blankToNull(columns.get(4)));
        school.setFundingType(FUNDING_MAPPING.getOrDefault(columns.get(5).trim(), "other"));
        school.setAnnualTuitionHkd(parseIntegerOrNull(columns.get(6)));
        school.setStudentTeacherRatio(parseDoubleOrNull(columns.get(7)));
        school.setSource(DataSourceEnum.EDB.getCode());
        school.setUpdatedAt(LocalDate.now().toString());
        return school;
    }

    /**
     * 簡易 CSV 切分，支援雙引號包裹與引號內逗號。
     *
     * @param line 一行 CSV 文本
     * @return 欄位清單
     */
    static List<String> splitCsvLine(String line) {
        List<String> columns = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                columns.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        columns.add(current.toString());
        return columns;
    }

    private String blankToNull(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Integer parseIntegerOrNull(String value) {
        try {
            String trimmed = value.trim().replace(",", "");
            return trimmed.isEmpty() ? null : Integer.valueOf(trimmed);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Double parseDoubleOrNull(String value) {
        try {
            String trimmed = value.trim();
            return trimmed.isEmpty() ? null : Double.valueOf(trimmed);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
