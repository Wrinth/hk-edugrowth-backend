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
        String status) {
}
