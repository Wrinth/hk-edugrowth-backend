package com.hkeducation.platform.job;

import com.hkeducation.platform.model.entity.SchoolEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 學校數據合併服務：以主數據（學校位置及資料）為骨幹，
 * 按正規化校名合併學校概覽的校網、學費、師生比與計劃參加狀況。
 *
 * <p>合併原則：只填補主數據缺失欄位，不覆蓋主數據已有值；
 * 未能配對的概覽記錄不新增學校，避免重複與幽靈數據。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class SchoolDataMergeService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SchoolDataMergeService.class);

    /**
     * 把概覽補充數據合併進主數據。
     *
     * @param baseSchools       主數據學校清單（原地補充）
     * @param enrichmentSchools 概覽補充清單
     * @return 成功配對數量
     */
    public int mergeEnrichment(List<SchoolEntity> baseSchools,
                               List<SchoolEntity> enrichmentSchools) {
        Map<String, SchoolEntity> index = new HashMap<>(baseSchools.size() * 2);
        for (SchoolEntity school : baseSchools) {
            index.putIfAbsent(normalizeName(school.getNameZh()), school);
        }
        int matched = 0;
        for (SchoolEntity enrichment : enrichmentSchools) {
            SchoolEntity target = index.get(normalizeName(enrichment.getNameZh()));
            if (target == null) {
                continue;
            }
            fillMissing(target, enrichment);
            matched++;
        }
        LOGGER.info("Enrichment merged, matched={}/{}", matched, enrichmentSchools.size());
        return matched;
    }

    private void fillMissing(SchoolEntity target, SchoolEntity enrichment) {
        if (target.getSchoolNet() == null) {
            target.setSchoolNet(enrichment.getSchoolNet());
        }
        if (target.getAnnualTuitionHkd() == null) {
            target.setAnnualTuitionHkd(enrichment.getAnnualTuitionHkd());
        }
        if (target.getTuitionHalfDayHkd() == null) {
            target.setTuitionHalfDayHkd(enrichment.getTuitionHalfDayHkd());
        }
        if (target.getTuitionFullDayHkd() == null) {
            target.setTuitionFullDayHkd(enrichment.getTuitionFullDayHkd());
        }
        if (target.getStudentTeacherRatio() == null) {
            target.setStudentTeacherRatio(enrichment.getStudentTeacherRatio());
        }
        target.setOfficialProfile(com.hkeducation.platform.job.store.EnrichmentStore
                .mergeProfiles(target.getOfficialProfile(), enrichment.getOfficialProfile()));
        if (target.getWebsite() == null) {
            target.setWebsite(enrichment.getWebsite());
        }
        if (target.getJoinsKindergartenEducationScheme() == null) {
            target.setJoinsKindergartenEducationScheme(
                    enrichment.getJoinsKindergartenEducationScheme());
        }
    }

    /**
     * 校名正規化：去除空白與常見標點，提高跨數據集配對率。
     *
     * @param name 原始校名
     * @return 正規化校名
     */
    static String normalizeName(String name) {
        if (name == null) {
            return "";
        }
        return name.replaceAll("[(（](本地課程|非本地課程)[)）]", "")
                .replaceAll("[(（]舊校名稱[:：][^)）]*[)）]", "")
                .replace("衞", "衛").replace("温", "溫")
                .replaceAll("[\\s　（）()\\-·・]", "");
    }
}
