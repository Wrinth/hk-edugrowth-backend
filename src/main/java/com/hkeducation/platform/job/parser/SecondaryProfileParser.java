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

    /** 資助類別原文。 */
    private static final String TYPE_AIDED = "資助";

    /** 官立類別原文。 */
    private static final String TYPE_GOVERNMENT = "官立";

    /** 按位津貼類別原文。 */
    private static final String TYPE_CAPUT = "按位津貼";

    /** 中學級數。 */
    private static final int GRADE_COUNT = 6;

    /** 概覽「中一入學」欄名。 */
    private static final String S1_ADMISSION_FIELD = "中一入學";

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
            school.setWebsite(CsvSupport.blankToNull(row.get("學校網址")));
            school.setOfficialProfile(officialProfile(row));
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

    /**
     * 由中學概覽批量欄位組裝官方底層資料。
     *
     * @param row 概覽行
     * @return 官方底層資料
     */
    private com.hkeducation.platform.model.vo.SchoolEnrichmentVO officialProfile(
            Map<String, String> row) {
        Map<String, Object> profile = ProfileSupport.collector();
        ProfileSupport.put(profile, "officialWebsite", row.get("學校網址"));
        ProfileSupport.put(profile, "phone", row.get("學校電話"));
        ProfileSupport.put(profile, "fax", row.get("學校傳真"));
        ProfileSupport.put(profile, "email", row.get("學校電郵"));
        ProfileSupport.put(profile, "supervisorName", row.get("校監_校管會主席姓名"));
        ProfileSupport.put(profile, "principalName", row.get("校長姓名"));
        ProfileSupport.put(profile, "sponsoringBody", row.get("辦學團體"));
        ProfileSupport.put(profile, "foundedYear", row.get("創校年份"));
        ProfileSupport.put(profile, "motto", row.get("校訓"));
        ProfileSupport.put(profile, "mission", row.get("辦學宗旨"));
        String area = CsvSupport.blankToNull(row.get("學校佔地面積"));
        if (area != null) {
            ProfileSupport.put(profile, "campusArea", area + " 平方米（家校會中學概覽 2025/26）");
        }
        ProfileSupport.put(profile, "languagePolicy", row.get("全校語文政策"));
        ProfileSupport.put(profile, "admissionRequirements", row.get(S1_ADMISSION_FIELD));
        ProfileSupport.put(profile, "tuitionYear", "2025/26");
        StringBuilder fees = new StringBuilder();
        for (int grade = 1; grade <= GRADE_COUNT; grade++) {
            String fee = CsvSupport.blankToNull(row.get("2025_2026學年學費S" + grade));
            if (fee == null) {
                continue;
            }
            if (fees.length() > 0) {
                fees.append("、");
            }
            fees.append("中").append(grade).append(" ").append(fee.replace("\"", ""));
        }
        if (fees.length() > 0) {
            ProfileSupport.put(profile, "annualTuitionFee",
                    fees + "（家校會中學概覽 2025/26）");
        }
        fillAdmissionAndStats(profile, row);
        return ProfileSupport.build(profile);
    }

    private String percent(String label, String value) {
        String cleaned = CsvSupport.blankToNull(value);
        return cleaned == null ? null : label + cleaned + "%";
    }

    private Integer parseIntOrNull(String value) {
        try {
            return Integer.valueOf(value.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private void fillAdmissionAndStats(Map<String, Object> profile, Map<String, String> row) {
        String s1Classes = CsvSupport.blankToNull(row.get("本學年中一班數"));
        if (s1Classes != null) {
            ProfileSupport.putGeneric(profile, "admissionQuota",
                    "本學年中一共 " + s1Classes + " 班（家校會中學概覽 2025/26）；"
                            + "中一學額以教育局派位公布為準");
        }
        StringBuilder counts = new StringBuilder();
        String[] grades = {"中一", "中二", "中三", "中四", "中五", "中六"};
        for (String grade : grades) {
            String count = CsvSupport.blankToNull(row.get("本學年" + grade + "班數"));
            if (count == null) {
                continue;
            }
            if (counts.length() > 0) {
                counts.append("、");
            }
            counts.append(grade).append(count);
        }
        if (counts.length() > 0) {
            ProfileSupport.put(profile, "classCounts", counts.toString());
            ProfileSupport.put(profile, "classCountsYear", "2025/26");
        }
        String teachers = CsvSupport.blankToNull(row.get("教師總人數"));
        if (teachers != null) {
            ProfileSupport.put(profile, "teacherCount",
                    "教師共 " + teachers + " 人（家校會中學概覽 2025/26）");
            ProfileSupport.putNumber(profile, "teacherCountNum", parseIntOrNull(teachers));
        }
        ProfileSupport.put(profile, "teacherQualificationStats", ProfileSupport.join(
                percent("學士", row.get("學士人數百分率")),
                percent("碩士/博士或以上", row.get("碩士_博士或以上人數百分率")),
                percent("已接受師資培訓", row.get("已接受師資培訓人數百分率"))));
        ProfileSupport.put(profile, "teacherExperienceStats", ProfileSupport.join(
                percent("0-4年", row.get("0至4年年資人數百分率")),
                percent("5-9年", row.get("5至9年年資人數百分率")),
                percent("10年以上", row.get("10年年資或以上人數百分率"))));
        ProfileSupport.put(profile, "facilities", row.get("學校設施"));
        String type = CsvSupport.blankToNull(row.get("學校類別"));
        if (TYPE_AIDED.equals(type) || TYPE_GOVERNMENT.equals(type) || TYPE_CAPUT.equals(type)) {
            ProfileSupport.putGeneric(profile, "admissionDeadline",
                    "2027/28 中一自行分配學位申請：2027 年 1 月 4 至 18 日；"
                            + "統一派位選校 2027 年 4 月上旬至 5 月上旬；"
                            + "結果 2027 年 7 月 6 日公布（教育局公布）");
            if (ProfileSupport.clean(row.get(S1_ADMISSION_FIELD)) == null) {
                ProfileSupport.putGeneric(profile, "admissionRequirements",
                        "經教育局中學學位分配辦法：自行分配學位由學校按校本準則甄選、"
                                + "統一派位按校網選校（教育局）");
            }
        }
    }
}
