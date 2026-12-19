package com.hkeducation.platform.model.dto;

import java.util.List;

/**
 * 持牌補習社分頁查詢條件 DTO（v2.9.0 後端分頁）。
 *
 * <p>空值代表不篩選該項；頁碼與每頁上限由 Service 層校驗，
 * 非法時拋出業務異常（40001）。</p>
 *
 * @author hk-education-platform team
 */
public class TutoringQueryDTO {

    /** 頁碼（由 0 開始）。 */
    private Integer page;

    /** 每頁數量（上限 60）。 */
    private Integer size;

    /** 名稱關鍵字（中文包含或英文不分大小寫包含）。 */
    private String keyword;

    /** 地區多選（空清單代表不限）。 */
    private List<String> districts;

    /** 課程類別。 */
    private String category;

    /** @return 頁碼 */
    public Integer getPage() {
        return page;
    }

    /** @param page 頁碼 */
    public void setPage(Integer page) {
        this.page = page;
    }

    /** @return 每頁數量 */
    public Integer getSize() {
        return size;
    }

    /** @param size 每頁數量 */
    public void setSize(Integer size) {
        this.size = size;
    }

    /** @return 名稱關鍵字 */
    public String getKeyword() {
        return keyword;
    }

    /** @param keyword 名稱關鍵字 */
    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    /** @return 地區多選 */
    public List<String> getDistricts() {
        return districts;
    }

    /** @param districts 地區多選 */
    public void setDistricts(List<String> districts) {
        this.districts = districts;
    }

    /** @return 課程類別 */
    public String getCategory() {
        return category;
    }

    /** @param category 課程類別 */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * toString：公開查詢條件，可安全輸出。
     *
     * @return 摘要字串
     */
    @Override
    public String toString() {
        return "TutoringQueryDTO[page=" + page + ", size=" + size
                + ", category=" + category + "]";
    }
}
