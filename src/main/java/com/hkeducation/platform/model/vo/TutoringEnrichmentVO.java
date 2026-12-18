package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 補習社深度補充數據（全部可選，有數據才展示）。
 *
 * @param officialWebsite 官網 URL
 * @param socialLinks 官方社群/查詢連結
 * @param coreSubjects 主打科目與年級
 * @param classFormat 授課模式
 * @param tutorBackgroundSummary 師資資格簡介
 * @param referenceFeeRange 公開參考收費區間
 * @param studentReviewSummary 教學風格客觀短評
 * @param studentReviewTags 教學風格標籤
 * @author hk-education-platform team
 */
public record TutoringEnrichmentVO(
        String officialWebsite,
        List<String> socialLinks,
        List<String> coreSubjects,
        String classFormat,
        String tutorBackgroundSummary,
        String referenceFeeRange,
        String studentReviewSummary,
        List<String> studentReviewTags,
        String minedAt,
        String status) {
}
