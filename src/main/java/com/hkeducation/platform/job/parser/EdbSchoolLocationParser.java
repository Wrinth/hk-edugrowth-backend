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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 教育局「學校位置及資料」解析器（SCH_LOC_EDB.csv，資料一線通每月更新）。
 *
 * <p>涵蓋幼稚園、幼稚園暨幼兒中心、小學與中學，是全港學校主數據源；
 * 校網、學費、師生比等欄位由學校概覽解析器按校名合併補充。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class EdbSchoolLocationParser implements DataParserStrategy {

    private static final Logger LOGGER = LoggerFactory.getLogger(EdbSchoolLocationParser.class);

    /** 官方學校類型到 StageEnum 編碼的映射。 */
    private static final Map<String, String> LEVEL_MAPPING = Map.of(
            "幼稚園", StageEnum.KINDERGARTEN.getCode(),
            "幼稚園暨幼兒中心", StageEnum.KINDERGARTEN.getCode(),
            "小學", StageEnum.PRIMARY.getCode(),
            "中學", StageEnum.SECONDARY.getCode());

    /** 官方資助種類到編碼的映射。 */
    private static final Map<String, String> FUNDING_MAPPING = Map.of(
            "資助", "aided",
            "官立", "government",
            "直接資助計劃", "dss",
            "私立", "private",
            "英基學校協會", "esf",
            "私立獨立學校計劃", "private-independent",
            "按位津貼", "caput");

    @Override
    public DataSourceEnum source() {
        return DataSourceEnum.EDB;
    }

    @Override
    public List<SchoolEntity> parse(InputStream inputStream) throws IOException {
        List<Map<String, String>> rows = CsvSupport.readRows(inputStream, ',');
        // 教育局 CSV 將上午校／下午校分行列示，以「地區 + 校名 + 級別」合併去重，
        // 授課時間合併顯示，其餘欄位以先到者為準、缺失時由後行補上。
        Map<String, SchoolEntity> merged = new LinkedHashMap<>(rows.size());
        int skippedRows = 0;
        for (Map<String, String> row : rows) {
            SchoolEntity school = parseRow(row);
            if (school == null) {
                skippedRows++;
                continue;
            }
            String key = school.getDistrict() + "|" + school.getNameZh() + "|" + school.getLevel();
            SchoolEntity existing = merged.get(key);
            if (existing == null) {
                merged.put(key, school);
            } else {
                mergeDuplicate(existing, school);
            }
        }
        List<SchoolEntity> schools = List.copyOf(merged.values());
        LOGGER.info("EDB school location parsed, valid={}, skipped={}, mergedDuplicates={}",
                schools.size(), skippedRows, rows.size() - skippedRows - schools.size());
        return schools;
    }

    private void mergeDuplicate(SchoolEntity existing, SchoolEntity duplicate) {
        boolean sessionMissing = duplicate.getSession() != null
                && existing.getSession() == null;
        boolean sessionNew = duplicate.getSession() != null
                && existing.getSession() != null
                && !existing.getSession().contains(duplicate.getSession());
        if (sessionMissing || sessionNew) {
            existing.setSession(existing.getSession() == null
                    ? duplicate.getSession()
                    : existing.getSession() + "、" + duplicate.getSession());
        }
        if (existing.getNameEn() == null) {
            existing.setNameEn(duplicate.getNameEn());
        }
        if (existing.getAddressZh() == null) {
            existing.setAddressZh(duplicate.getAddressZh());
        }
        if (existing.getLongitude() == null) {
            existing.setLongitude(duplicate.getLongitude());
        }
        if (existing.getLatitude() == null) {
            existing.setLatitude(duplicate.getLatitude());
        }
        if (existing.getGender() == null) {
            existing.setGender(duplicate.getGender());
        }
        if (existing.getReligion() == null) {
            existing.setReligion(duplicate.getReligion());
        }
        if (existing.getWebsite() == null) {
            existing.setWebsite(duplicate.getWebsite());
        }
        if (existing.getFundingType() == null) {
            existing.setFundingType(duplicate.getFundingType());
        }
        existing.setOfficialProfile(com.hkeducation.platform.job.store.EnrichmentStore
                .mergeProfiles(existing.getOfficialProfile(), duplicate.getOfficialProfile()));
    }

    private SchoolEntity parseRow(Map<String, String> row) {
        String id = CsvSupport.blankToNull(row.get("SCHOOL NO."));
        String nameZh = CsvSupport.blankToNull(row.get("中文名稱"));
        String level = LEVEL_MAPPING.getOrDefault(
                CsvSupport.blankToNull(row.get("學校類型")), null);
        if (id == null || nameZh == null || level == null) {
            return null;
        }
        SchoolEntity school = new SchoolEntity();
        // SCHOOL NO. 在不同學校類型間可重複，以級別前綴保證全域唯一。
        school.setId(level + "-" + id);
        school.setNameZh(nameZh);
        school.setNameEn(CsvSupport.blankToNull(row.get("ENGLISH NAME")));
        school.setLevel(level);
        school.setCategory(CsvSupport.blankToNull(row.get("中文類別")));
        school.setDistrict(CsvSupport.blankToNull(row.get("分區")));
        school.setAddressZh(CsvSupport.blankToNull(row.get("中文地址")));
        school.setLongitude(CsvSupport.parseDoubleOrNull(row.get("經度")));
        school.setLatitude(CsvSupport.parseDoubleOrNull(row.get("緯度")));
        school.setSession(CsvSupport.blankToNull(row.get("學校授課時間")));
        school.setGender(CsvSupport.blankToNull(row.get("就讀學生性別")));
        school.setReligion(CsvSupport.blankToNull(row.get("宗教")));
        school.setWebsite(CsvSupport.blankToNull(row.get("網頁")));
        String funding = CsvSupport.blankToNull(row.get("資助種類"));
        school.setFundingType(funding == null ? null
                : FUNDING_MAPPING.getOrDefault(funding, "other"));
        java.util.Map<String, Object> profile = ProfileSupport.collector();
        ProfileSupport.put(profile, "phone", row.get("聯絡電話"));
        ProfileSupport.put(profile, "fax", row.get("傳真號碼"));
        school.setOfficialProfile(ProfileSupport.build(profile));
        school.setSource(DataSourceEnum.EDB.getCode());
        school.setUpdatedAt(LocalDate.now().toString());
        return school;
    }
}
