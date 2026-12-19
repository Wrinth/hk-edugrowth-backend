package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 持牌補習社卡片輕量 VO（v2.9.0 分頁接口）。
 *
 * <p>基本欄位加深度資料摘要，不含家長回報票數；
 * 全字段見 {@link TutoringVO}（詳情／批量接口）。</p>
 *
 * @param id 補習社唯一編號
 * @param nameZh 中文名稱
 * @param nameEn 英文名稱
 * @param district 所屬地區
 * @param addressZh 詳細地址
 * @param registrationNo 教育局註冊編號
 * @param courseCategories 課程類別
 * @param session 授課時間
 * @param deepData 是否已有人工挖掘深度資料（種子）
 * @param enrichment 補充數據摘要（無補充數據時為 null）
 * @author hk-education-platform team
 */
public record TutoringCardVO(
        String id,
        String nameZh,
        String nameEn,
        String district,
        String addressZh,
        String registrationNo,
        List<String> courseCategories,
        String session,
        boolean deepData,
        TutoringEnrichmentSummaryVO enrichment) {
}
