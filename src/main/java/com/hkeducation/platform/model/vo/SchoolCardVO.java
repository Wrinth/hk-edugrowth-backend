package com.hkeducation.platform.model.vo;

/**
 * 學校卡片輕量 VO（v2.9.0 分頁／配對接口）。
 *
 * <p>只含列表卡片所需欄位與補充數據摘要，不含經緯度與長文；
 * 全字段見 {@link SchoolVO}（詳情接口）。</p>
 *
 * @param id 學校唯一編號
 * @param nameZh 學校中文名稱
 * @param nameEn 學校英文名稱
 * @param level 級別編碼
 * @param district 所屬地區
 * @param schoolNet 小一校網
 * @param fundingType 資助類別編碼
 * @param annualTuitionHkd 每年學費（港元，未公開為 null）
 * @param tuitionHalfDayHkd 半日班全年學費（港元，幼稚園適用）
 * @param tuitionFullDayHkd 全日班全年學費（港元，幼稚園適用）
 * @param studentTeacherRatio 師生比例（未公開為 null）
 * @param addressZh 學校中文地址
 * @param website 學校網頁
 * @param category 學校類別（官方中文類別）
 * @param gender 就讀學生性別
 * @param religion 宗教背景
 * @param session 授課時間（全日／上午／下午）
 * @param joinsKindergartenEducationScheme 是否參加幼稚園教育計劃
 * @param updatedAt 數據更新日期
 * @param sourceUrl 數據來源地址
 * @param deepData 是否已有人工挖掘深度資料（種子）
 * @param completeness 關鍵欄位完整度（與前端 completenessOf 對齊）
 * @param enrichment 補充數據摘要（無補充數據時為 null）
 * @author hk-education-platform team
 */
public record SchoolCardVO(
        String id,
        String nameZh,
        String nameEn,
        String level,
        String district,
        String schoolNet,
        String fundingType,
        Integer annualTuitionHkd,
        Integer tuitionHalfDayHkd,
        Integer tuitionFullDayHkd,
        Double studentTeacherRatio,
        String addressZh,
        String website,
        String category,
        String gender,
        String religion,
        String session,
        Boolean joinsKindergartenEducationScheme,
        String updatedAt,
        String sourceUrl,
        boolean deepData,
        Completeness completeness,
        SchoolEnrichmentSummaryVO enrichment) {

    /**
     * 關鍵欄位完整度（通用與校本分開計，與前端 completenessOf 對齊）。
     *
     * @param done 已有數據的關鍵欄位數
     * @param total 關鍵欄位總數（按級別／N 班調整）
     * @param generic 已有數據中屬通用數據的欄位數
     * @param schoolBased 已有數據中屬校本數據的欄位數
     * @param complete 是否關鍵欄位齊全
     */
    public record Completeness(int done, int total, int generic, int schoolBased,
                               boolean complete) {
    }
}
