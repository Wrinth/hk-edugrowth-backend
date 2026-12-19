package com.hkeducation.platform.model.vo;

import java.util.Map;

/**
 * 學校數據總覽 VO（v2.9.0，供首頁覆蓋說明與篩選選項計數）。
 *
 * <p>覆蓋統計與前端 coverageSplit 對齊：通用與校本分開計，
 * total 為全港學校總數。</p>
 *
 * @param totalSchools 全港學校總數
 * @param deepCount 已深度覆蓋學校數（有深度種子或挖掘日期）
 * @param completeCount 關鍵欄位齊全學校數
 * @param byLevel 按級別計數
 * @param byDistrict 按地區計數
 * @param bySchoolNet 按小一校網計數（只計有校網資料者）
 * @param coverage 關鍵欄位覆蓋（admissionDeadline／admissionQuota／
 *        admissionRequirements／openDayDate）
 * @author hk-education-platform team
 */
public record SchoolMetaVO(
        long totalSchools,
        long deepCount,
        long completeCount,
        Map<String, Long> byLevel,
        Map<String, Long> byDistrict,
        Map<String, Long> bySchoolNet,
        Map<String, Coverage> coverage) {

    /**
     * 單一欄位覆蓋統計（通用與校本分開計）。
     *
     * @param generic 通用數據學校數（教育局通用日程／容量等，非校本）
     * @param schoolBased 校本數據學校數
     * @param total 全港學校總數
     */
    public record Coverage(long generic, long schoolBased, long total) {
    }
}
