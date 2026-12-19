package com.hkeducation.platform.model.dto;

import java.util.List;

/**
 * 補習社深度補充批量更新請求項（冪等合併，null 欄位不覆蓋既有值）。
 *
 * @param tutoringId 目標編號
 * @param officialWebsite 官網 URL
 * @param socialLinks 官方社群/查詢連結
 * @param coreSubjects 主打科目與年級
 * @param classFormat 授課模式
 * @param tutorBackgroundSummary 師資資格簡介
 * @param referenceFeeRange 公開參考收費區間
 * @param studentReviewSummary 教學風格客觀短評
 * @param studentReviewTags 教學風格標籤
 * @param minedAt 深度資料挖掘日期（YYYY-MM-DD）
 * @param status 狀態（active/closed）
 * @param foundedYear 創辦年份
 * @param phone 聯絡電話（公開資料）
 * @param email 聯絡電郵（公開資料）
 * @param branchInfo 分校資訊
 * @param courseDetails 課程詳情
 * @param classSize 班級人數/形式細節
 * @param trialLessonInfo 試堂安排
 * @param facilities 校舍/中心設施
 * @param admissionInfo 報名安排
 * @param fax 傳真（公開資料）
 * @author hk-education-platform team
 */
public record TutoringEnrichmentDTO(
        @jakarta.validation.constraints.NotBlank String tutoringId,
        String officialWebsite,
        List<String> socialLinks,
        List<String> coreSubjects,
        String classFormat,
        String tutorBackgroundSummary,
        String referenceFeeRange,
        String studentReviewSummary,
        List<String> studentReviewTags,
        String minedAt,
        String status,
        String foundedYear,
        String phone,
        String email,
        String branchInfo,
        String courseDetails,
        String classSize,
        String trialLessonInfo,
        String facilities,
        String admissionInfo,
        String fax) {
}
