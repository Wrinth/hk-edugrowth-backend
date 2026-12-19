package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 持牌補習社分頁查詢結果 VO（v2.9.0，輕量卡片）。
 *
 * @param total 符合篩選的補習社總數
 * @param page 頁碼（由 0 開始）
 * @param size 每頁數量
 * @param totalPages 總頁數（無結果時為 0）
 * @param items 本頁補習社卡片
 * @author hk-education-platform team
 */
public record TutoringPageVO(
        long total,
        int page,
        int size,
        int totalPages,
        List<TutoringCardVO> items) {
}
