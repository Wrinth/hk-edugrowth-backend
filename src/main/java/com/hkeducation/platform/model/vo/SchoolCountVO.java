package com.hkeducation.platform.model.vo;

/**
 * 學校篩選計數結果 VO（v2.9.0，與分頁接口同一套篩選參數）。
 *
 * @param total 符合篩選的學校總數
 * @param excludedUnknownTuition 因學費待核實未計入的學校數
 *        （有學費上限且未包含待核實時計算，否則為 0）
 * @author hk-education-platform team
 */
public record SchoolCountVO(long total, long excludedUnknownTuition) {
}
