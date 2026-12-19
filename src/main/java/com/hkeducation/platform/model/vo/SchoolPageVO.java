package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 學校分頁查詢結果 VO（v2.9.0）。
 *
 * @param total 符合篩選的學校總數
 * @param page 頁碼（由 0 開始）
 * @param size 每頁數量
 * @param totalPages 總頁數（無結果時為 0）
 * @param excludedUnknownTuition 因學費待核實未計入的學校數
 *        （有學費上限且未包含待核實時計算，否則為 0）
 * @param items 本頁學校卡片
 * @author hk-education-platform team
 */
public record SchoolPageVO(
        long total,
        int page,
        int size,
        int totalPages,
        long excludedUnknownTuition,
        List<SchoolCardVO> items) {
}
