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

    /** 概覽「提供2-3歲幼兒服務」欄名。 */
    private static final String PN_SERVICE_FIELD = "提供2-3歲幼兒服務";

    /** 概覽肯定值。 */
    private static final String YES = "有";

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
            school.setWebsite(CsvSupport.blankToNull(row.get("學校網址")));
            school.setOfficialProfile(officialProfile(row, scheme));
            school.setSource(DataSourceEnum.EDB.getCode());
            school.setUpdatedAt(LocalDate.now().toString());
            schools.add(school);
        }
        LOGGER.info("Kindergarten profile parsed, rows={}", schools.size());
        return schools;
    }

    /**
     * 由幼稚園概覽批量欄位組裝官方底層資料（電話、電郵、N 班等）。
     *
     * @param row    概覽行
     * @param scheme 是否參加幼稚園教育計劃原文
     * @return 官方底層資料
     */
    private com.hkeducation.platform.model.vo.SchoolEnrichmentVO officialProfile(
            Map<String, String> row, String scheme) {
        Map<String, Object> profile = ProfileSupport.collector();
        ProfileSupport.put(profile, "officialWebsite", row.get("學校網址"));
        ProfileSupport.put(profile, "phone", row.get("電話"));
        ProfileSupport.put(profile, "fax", row.get("傳真"));
        ProfileSupport.put(profile, "email", row.get("電郵"));
        ProfileSupport.put(profile, "supervisorName", row.get("校監姓名"));
        ProfileSupport.put(profile, "principalName", row.get("校長姓名"));
        ProfileSupport.put(profile, "foundedYear", row.get("創校年份"));
        ProfileSupport.put(profile, "mission", row.get("學校使命及抱負"));
        ProfileSupport.put(profile, "tuitionYear", "2026/27");
        String capacity = CsvSupport.blankToNull(row.get("已使用課室的總容額"));
        if (capacity != null) {
            ProfileSupport.putGeneric(profile, "admissionQuota",
                    "註冊課室總容額 " + capacity + " 人（教育局幼稚園概覽 2026/27，非當屆招生名額）");
        }
        String teachers = CsvSupport.blankToNull(row.get("校長及教學人員_總人數"));
        if (teachers != null) {
            ProfileSupport.put(profile, "teacherCount",
                    "校長及教學人員共 " + teachers + " 人（教育局幼稚園概覽 2026/27）");
            ProfileSupport.putNumber(profile, "teacherCountNum", parseIntOrNull(teachers));
        }
        ProfileSupport.put(profile, "facilities", ProfileSupport.join(
                facility(row, "戶外遊戲場地"), facility(row, "室內遊戲場地"),
                facility(row, "音樂室"),
                CsvSupport.blankToNull(row.get("其他特別室")) == null ? null
                        : "其他特別室：" + row.get("其他特別室")));
        boolean schemeJoined = "有參加".equals(scheme);
        if (schemeJoined) {
            ProfileSupport.putGeneric(profile, "admissionDeadline",
                    "2027/28 K1：註冊證申請 2026 年 9 至 11 月（最遲 11 月 30 日）；"
                            + "學校 12 月 11 日前通知結果；統一註冊日期 2027 年 1 月 7 至 9 日"
                            + "（教育局 K1 收生安排，校本報名日期以學校公布為準）");
            ProfileSupport.putGeneric(profile, "admissionRequirements",
                    "入讀參加計劃幼稚園 K1 須持有效幼稚園入學註冊證／入學許可書；"
                            + "校本收生程序、面見安排以學校公布為準（教育局）");
        }
        String applicationEnd = CsvSupport.blankToNull(row.get("結束申請日期"));
        if (applicationEnd != null) {
            ProfileSupport.put(profile, "admissionDeadline",
                    "申請截止：" + applicationEnd + "（教育局幼稚園概覽 2026/27）");
        }
        if (YES.equals(CsvSupport.blankToNull(row.get(PN_SERVICE_FIELD)))) {
            ProfileSupport.putGeneric(profile, "preNurseryAge", "2 至 3 歲（幼兒班 PN）");
            String pnCount = CsvSupport.blankToNull(row.get("收錄2-3歲級別兒童人數"));
            if (pnCount != null) {
                ProfileSupport.putGeneric(profile, "preNurseryQuota",
                        "收錄 2-3 歲級別兒童 " + pnCount + " 人（教育局幼稚園概覽 2026/27）");
            }
            ProfileSupport.put(profile, "preNurseryInfo",
                    "設 2-3 歲幼兒服務（教育局幼稚園概覽 2026/27）；N 班學費與報名日期以學校公布為準");
        }
        return ProfileSupport.build(profile);
    }

    private String facility(Map<String, String> row, String key) {
        return YES.equals(CsvSupport.blankToNull(row.get(key))) ? key : null;
    }

    private Integer parseIntOrNull(String value) {
        try {
            return Integer.valueOf(value.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
