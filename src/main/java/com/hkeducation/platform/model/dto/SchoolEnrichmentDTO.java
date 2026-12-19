package com.hkeducation.platform.model.dto;

import java.util.List;

/**
 * 學校深度補充批量更新請求項（冪等合併，null 欄位不覆蓋既有值）。
 *
 * @param schoolId 目標編號
 * @param officialWebsite 官網 URL
 * @param socialLinks 官方社群連結（YouTube/IG/Facebook）
 * @param annualTuitionFee 全年學費/雜費參考
 * @param teachingLanguage 教學語言
 * @param teacherQualificationSummary 師資亮點
 * @param feederSchoolsOrAchievements 升學去向/結龍/DSE 戰績
 * @param parentReviewSummary 校風與面試特色中立摘要
 * @param parentReviewTags 中性口碑標籤（3-5 個）
 * @param minedAt 深度資料挖掘日期（YYYY-MM-DD）
 * @param status 狀態（active/closed）
 * @param motto 校訓
 * @param mission 辦學宗旨
 * @param sponsoringBody 辦學團體
 * @param foundedYear 創校年份
 * @param phone 聯絡電話（公開資料）
 * @param email 聯絡電郵（公開資料）
 * @param principalName 校長姓名（公開資料）
 * @param teacherCount 教師人數
 * @param classStructure 班級結構
 * @param studentCount 學生人數
 * @param mediumOfInstruction 授課語言（英中/中中/三語等）
 * @param languagePolicy 語文政策
 * @param bandReference Band 參考（非官方，須帶參考字眼）
 * @param admissionInfo 收生安排/申請日期
 * @param facilities 校舍設施
 * @param extracurricularActivities 課外活動
 * @param schoolBusInfo 校車安排
 * @param lunchInfo 午膳安排
 * @param throughTrainInfo 結龍/一條龍/直屬關係
 * @param classCounts 各級班數（格式「中一4、中二4…」，前端解析成表）
 * @param classCountsYear 班數所屬學年（如 2025/26）
 * @param teacherCountNum 教師人數數字（規模百分位計算用）
 * @param teacherQualificationStats 師資學歷百分比（格式「教育文憑58%、學士100%…」）
 * @param teacherExperienceStats 師資年資百分比（格式「0-4年53%、5-9年17%、10年以上30%」）
 * @param fax 傳真（公開資料）
 * @param supervisorName 校監/校管會主席（公開資料）
 * @param admissionDeadline 報名／面試截止日期（含學年，如 2026/27 學年 10 月 31 日截止）
 * @param admissionQuota 收生名額（如小一 150 個學額、中一自行分配約 40 個）
 * @param admissionRequirements 收生要求（年齡、文件、面試準則等公開資料）
 * @param tuitionYear 學費所屬學年（如 2025/26）
 * @param openDayDate 開放日／簡介會日期（含學年，如 2026/27 學年 10 月 18 日；可含 YYYY-MM-DD 供前端加入任務）
 * @param preNurseryInfo N 班資料（收生年齡、名額、學費，公開資料）
 * @param preNurseryAge N 班收生年齡（如滿 2 歲、2 歲至 2 歲 11 個月）
 * @param preNurseryTuitionHalfDay N 班半日全年學費（港元，與 K1-K3 分開）
 * @param preNurseryTuitionFullDay N 班全日全年學費（港元，與 K1-K3 分開）
 * @param preNurseryTuitionYear N 班學費所屬學年（如 2026/27）
 * @param preNurseryQuota N 班名額（如半日 48 個；在讀人數不作名額）
 * @param campusArea 校舍佔地面積（家校會概覽）
 * @param preNurseryAdmissionDate N 班報名日期／時段（含學年）
 * @param preNurseryTuitionMonthly N 班月費短文字（官網只列月費，不乘算）
 * @param genericFields 通用數據欄位名清單（如教育局通用日程／容量班數，非校本數據；前端須標示）
 * @author hk-education-platform team
 */
public record SchoolEnrichmentDTO(
        @jakarta.validation.constraints.NotBlank String schoolId,
        String officialWebsite,
        List<String> socialLinks,
        String annualTuitionFee,
        String teachingLanguage,
        String teacherQualificationSummary,
        String feederSchoolsOrAchievements,
        String parentReviewSummary,
        List<String> parentReviewTags,
        String minedAt,
        String status,
        String motto,
        String mission,
        String sponsoringBody,
        String foundedYear,
        String phone,
        String email,
        String principalName,
        String teacherCount,
        String classStructure,
        String studentCount,
        String mediumOfInstruction,
        String languagePolicy,
        String bandReference,
        String admissionInfo,
        String facilities,
        String extracurricularActivities,
        String schoolBusInfo,
        String lunchInfo,
        String throughTrainInfo,
        String classCounts,
        String classCountsYear,
        Integer teacherCountNum,
        String teacherQualificationStats,
        String teacherExperienceStats,
        String fax,
        String supervisorName,
        String admissionDeadline,
        String admissionQuota,
        String admissionRequirements,
        String tuitionYear,
        String openDayDate,
        String preNurseryInfo,
        String preNurseryAge,
        Integer preNurseryTuitionHalfDay,
        Integer preNurseryTuitionFullDay,
        String preNurseryTuitionYear,
        String preNurseryQuota,
        String campusArea,
        String preNurseryAdmissionDate,
        List<String> genericFields,
        String preNurseryTuitionMonthly) {
}
