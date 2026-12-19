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

    /** 資助類別原文。 */
    private static final String TYPE_AIDED = "資助";

    /** 官立類別原文。 */
    private static final String TYPE_GOVERNMENT = "官立";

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
            school.setWebsite(CsvSupport.blankToNull(row.get("學校網址")));
            school.setOfficialProfile(officialProfile(row));
            school.setSource(DataSourceEnum.CHSC.getCode());
            school.setUpdatedAt(LocalDate.now().toString());
            schools.add(school);
        }
        LOGGER.info("Primary school profile parsed, rows={}", schools.size());
        return schools;
    }

    /**
     * 由小學概覽批量欄位組裝官方底層資料。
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
            ProfileSupport.put(profile, "campusArea", area + " 平方米（家校會小學概覽 2025）");
        }
        ProfileSupport.put(profile, "mediumOfInstruction", row.get("教學語言"));
        ProfileSupport.put(profile, "teachingLanguage", row.get("教學語言"));
        ProfileSupport.put(profile, "throughTrainInfo", ProfileSupport.join(
                labelled("一條龍中學", row.get("一條龍中學")),
                labelled("直屬中學", row.get("直屬中學")),
                labelled("聯繫中學", row.get("聯繫中學"))));
        ProfileSupport.put(profile, "tuitionYear", "2025/26");
        String fee = CsvSupport.blankToNull(row.get("學費"));
        if (fee != null) {
            ProfileSupport.put(profile, "annualTuitionFee",
                    fee.replace("\"", "") + "（家校會小學概覽 2025）");
        }
        String p1Classes = CsvSupport.blankToNull(row.get("本學年小一班數"));
        if (p1Classes != null) {
            ProfileSupport.putGeneric(profile, "admissionQuota",
                    "本學年小一共 " + p1Classes + " 班（家校會小學概覽 2025）；"
                            + "小一學額以教育局派位公布為準");
        }
        ProfileSupport.put(profile, "classCounts", classCounts(row,
                new String[] {"小一", "小二", "小三", "小四", "小五", "小六"}, "本學年"));
        ProfileSupport.put(profile, "classCountsYear", "2025/26");
        String teachers = CsvSupport.blankToNull(row.get("上學年教師總人數"));
        if (teachers != null) {
            ProfileSupport.put(profile, "teacherCount",
                    "教師共 " + teachers + " 人（家校會小學概覽 2025）");
            ProfileSupport.putNumber(profile, "teacherCountNum", parseIntOrNull(teachers));
        }
        ProfileSupport.put(profile, "teacherQualificationStats", ProfileSupport.join(
                percent("學士", row.get("上學年學士人數百分率")),
                percent("碩士/博士或以上", row.get("上學年碩士_博士或以上人數百分率")),
                percent("已接受師資培訓", row.get("上學年已接受師資培訓人數百分率"))));
        ProfileSupport.put(profile, "teacherExperienceStats", ProfileSupport.join(
                percent("0-4年", row.get("上學年0至4年年資人數百分率")),
                percent("5-9年", row.get("上學年5至9年年資人數百分率")),
                percent("10年以上", row.get("上學年10年年資或以上人數百分率"))));
        ProfileSupport.put(profile, "facilities", ProfileSupport.join(
                countLabel("課室", row.get("課室數目")), countLabel("禮堂", row.get("禮堂數目")),
                countLabel("操場", row.get("操場數目")), countLabel("圖書館", row.get("圖書館數目")),
                row.get("特別室")));
        ProfileSupport.put(profile, "schoolBusInfo", row.get("校車"));
        ProfileSupport.put(profile, "lunchInfo", row.get("午膳安排"));
        String type = CsvSupport.blankToNull(row.get("學校類別1"));
        if (TYPE_AIDED.equals(type) || TYPE_GOVERNMENT.equals(type)) {
            ProfileSupport.putGeneric(profile, "admissionDeadline",
                    "2027/28 小一入學統籌辦法：自行分配學位申請 2026 年 9 月 17 至 25 日（電子平台）"
                            + "／9 月 21 至 25 日（紙本）；統一派位選校 2027 年 1 月 18 至 24 日"
                            + "（教育局公布）");
            ProfileSupport.putGeneric(profile, "admissionRequirements",
                    "經教育局小一入學統籌辦法：自行分配學位按計分準則、統一派位按校網選校（教育局）");
        }
        return ProfileSupport.build(profile);
    }

    private String labelled(String label, String value) {
        String cleaned = ProfileSupport.clean(value);
        return cleaned == null ? null : label + "：" + cleaned;
    }

    private String percent(String label, String value) {
        String cleaned = CsvSupport.blankToNull(value);
        return cleaned == null ? null : label + cleaned + "%";
    }

    private String countLabel(String label, String value) {
        String cleaned = CsvSupport.blankToNull(value);
        return cleaned == null || "0".equals(cleaned) ? null : label + cleaned + "間";
    }

    private String classCounts(Map<String, String> row, String[] grades, String prefix) {
        StringBuilder builder = new StringBuilder();
        for (String grade : grades) {
            String count = CsvSupport.blankToNull(row.get(prefix + grade + "班數"));
            if (count == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("、");
            }
            builder.append(grade).append(count);
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private Integer parseIntOrNull(String value) {
        try {
            return Integer.valueOf(value.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
