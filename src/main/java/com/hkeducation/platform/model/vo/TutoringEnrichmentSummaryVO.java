package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 補習社卡片用深度資料摘要（v2.9.0 分頁輕量 VO）。
 *
 * <p>只保留卡片所需短欄位；全字段見 {@link TutoringEnrichmentVO}。
 * 無補充數據時整個摘要為 null（前端以此判斷深度資料標籤）。</p>
 *
 * @param status 狀態（active／closed）
 * @param minedAt 深度資料挖掘日期（YYYY-MM-DD）
 * @param officialWebsite 官網 URL
 * @param referenceFeeRange 公開參考收費區間
 * @param coreSubjects 主打科目與年級
 * @param classFormat 授課模式
 * @author hk-education-platform team
 */
public record TutoringEnrichmentSummaryVO(
        String status,
        String minedAt,
        String officialWebsite,
        String referenceFeeRange,
        List<String> coreSubjects,
        String classFormat) {

    /**
     * 由全字段補充數據抽取卡片摘要。
     *
     * @param enrichment 補充數據
     * @return 摘要；輸入為 null 時回 null
     */
    public static TutoringEnrichmentSummaryVO from(TutoringEnrichmentVO enrichment) {
        if (enrichment == null) {
            return null;
        }
        return new TutoringEnrichmentSummaryVO(
                enrichment.status(),
                enrichment.minedAt(),
                enrichment.officialWebsite(),
                enrichment.referenceFeeRange(),
                enrichment.coreSubjects(),
                enrichment.classFormat());
    }
}
