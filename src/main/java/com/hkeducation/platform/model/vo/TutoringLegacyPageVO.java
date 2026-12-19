package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 持牌補習社舊版分頁結果 VO（兼容既有 GET /tutoring 回應格式）。
 *
 * @param total 符合篩選的補習社總數
 * @param page 頁碼（由 0 開始，舊版自動夾取至合法範圍）
 * @param size 每頁數量（舊版自動夾取至 1 至 100）
 * @param items 本頁補習社全字段 VO
 * @author hk-education-platform team
 */
public record TutoringLegacyPageVO(
        long total,
        int page,
        int size,
        List<TutoringVO> items) {
}
