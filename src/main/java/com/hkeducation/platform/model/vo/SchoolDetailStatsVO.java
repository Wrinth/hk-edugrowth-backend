package com.hkeducation.platform.model.vo;

import java.util.Map;

/**
 * 學校詳情比較統計 VO（v2.9.0，邏輯與前端詳情面板對齊）。
 *
 * <p>百分位樣本不足 10 間時為 null；師資平均只列本校有數據且
 * 全港同標籤樣本達 10 間的標籤。</p>
 *
 * @param tuitionPercentile 學費百分位（高於同學段有學費學校的百分比，
 *        本校免學費／待核實或樣本不足時為 null）
 * @param tuitionPeers 同學段有公開學費（大於 0）學校數
 * @param qualificationAverages 師資學歷各標籤全港平均（標籤到平均與樣本數）
 * @param experienceAverages 師資年資各標籤全港平均（標籤到平均與樣本數）
 * @param teacherCountPercentile 教師人數百分位（比同學段已收錄學校多的百分比）
 * @param teacherCountSample 同學段教師人數樣本數
 * @param classTotalPercentile 全校總班數百分位（比同學段已收錄學校多的百分比）
 * @param classTotalSample 同學段總班數樣本數
 * @author hk-education-platform team
 */
public record SchoolDetailStatsVO(
        Integer tuitionPercentile,
        int tuitionPeers,
        Map<String, StatAverage> qualificationAverages,
        Map<String, StatAverage> experienceAverages,
        Integer teacherCountPercentile,
        int teacherCountSample,
        Integer classTotalPercentile,
        int classTotalSample) {

    /**
     * 單一統計標籤的全港平均。
     *
     * @param avg 平均百分比（四捨五入至整數）
     * @param n 樣本學校數
     */
    public record StatAverage(int avg, int n) {
    }
}
