package com.hkeducation.platform.model.vo;

import java.util.List;

/**
 * 升中 Band 配對結果 VO（v2.9.0，與前端 matchSchools 對齊）。
 *
 * <p>各組按校名排序並截取至每組上限；counts 為截取前的完整組別數。
 * Band 參考為非官方整理資料，前端須保留參考字眼。</p>
 *
 * @param reach 進取組（學校 Band 高於孩子傾向）
 * @param match 匹配組（同 Band）
 * @param safe 穩陣組（學校 Band 低於孩子傾向）
 * @param unknown Band 參考整理中
 * @param counts 各組完整數量（截取前）
 * @author hk-education-platform team
 */
public record SchoolMatchVO(
        List<SchoolCardVO> reach,
        List<SchoolCardVO> match,
        List<SchoolCardVO> safe,
        List<SchoolCardVO> unknown,
        Counts counts) {

    /**
     * 配對各組完整數量。
     *
     * @param reach 進取組數量
     * @param match 匹配組數量
     * @param safe 穩陣組數量
     * @param unknown 整理中數量
     */
    public record Counts(long reach, long match, long safe, long unknown) {
    }
}
