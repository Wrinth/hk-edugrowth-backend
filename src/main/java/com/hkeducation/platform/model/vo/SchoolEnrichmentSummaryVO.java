package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 學校卡片用深度資料摘要（v2.9.0 分頁輕量 VO）。
 *
 * <p>只保留卡片與篩選所需短欄位，不含辦學宗旨、設施、口碑等長文；
 * 全字段見 {@link SchoolEnrichmentVO}（詳情接口）。無補充數據時整個摘要為 null。</p>
 *
 * @param status 狀態（active／closed）
 * @param minedAt 深度資料挖掘日期（YYYY-MM-DD）
 * @param genericFields 通用數據欄位名清單（非校本數據，前端須標示）
 * @param officialWebsite 官網 URL
 * @param mediumOfInstruction 授課語言（英中／中中／三語等）
 * @param teachingLanguage 教學語言
 * @param phone 聯絡電話（公開資料）
 * @param email 聯絡電郵（公開資料）
 * @param admissionDeadline 報名／面試截止日期
 * @param admissionQuota 收生名額
 * @param admissionRequirements 收生要求
 * @param openDayDate 開放日／簡介會日期
 * @param tuitionYear 學費所屬學年
 * @param throughTrainInfo 結龍／一條龍／直屬關係
 * @param preNurseryAge N 班收生年齡
 * @param preNurseryTuitionHalfDay N 班半日全年學費（港元）
 * @param preNurseryTuitionFullDay N 班全日全年學費（港元）
 * @param preNurseryTuitionMonthly N 班月費短文字
 * @param preNurseryTuitionYear N 班學費所屬學年
 * @param preNurseryQuota N 班名額
 * @param preNurseryAdmissionDate N 班報名日期／時段
 * @param bandReference Band 參考（非官方，升中配對用）
 * @author hk-education-platform team
 */
public record SchoolEnrichmentSummaryVO(
        String status,
        String minedAt,
        List<String> genericFields,
        String officialWebsite,
        String mediumOfInstruction,
        String teachingLanguage,
        String phone,
        String email,
        String admissionDeadline,
        String admissionQuota,
        String admissionRequirements,
        String openDayDate,
        String tuitionYear,
        String throughTrainInfo,
        String preNurseryAge,
        Integer preNurseryTuitionHalfDay,
        Integer preNurseryTuitionFullDay,
        String preNurseryTuitionMonthly,
        String preNurseryTuitionYear,
        String preNurseryQuota,
        String preNurseryAdmissionDate,
        String bandReference) {

    /**
     * 由全字段補充數據抽取卡片摘要。
     *
     * @param enrichment 有效補充數據（官方底層與深度種子合併後）
     * @return 摘要；輸入為 null 時回 null
     */
    public static SchoolEnrichmentSummaryVO from(SchoolEnrichmentVO enrichment) {
        if (enrichment == null) {
            return null;
        }
        return new SchoolEnrichmentSummaryVO(
                enrichment.status(),
                enrichment.minedAt(),
                enrichment.genericFields(),
                enrichment.officialWebsite(),
                enrichment.mediumOfInstruction(),
                enrichment.teachingLanguage(),
                enrichment.phone(),
                enrichment.email(),
                enrichment.admissionDeadline(),
                enrichment.admissionQuota(),
                enrichment.admissionRequirements(),
                enrichment.openDayDate(),
                enrichment.tuitionYear(),
                enrichment.throughTrainInfo(),
                enrichment.preNurseryAge(),
                enrichment.preNurseryTuitionHalfDay(),
                enrichment.preNurseryTuitionFullDay(),
                enrichment.preNurseryTuitionMonthly(),
                enrichment.preNurseryTuitionYear(),
                enrichment.preNurseryQuota(),
                enrichment.preNurseryAdmissionDate(),
                enrichment.bandReference());
    }
}
