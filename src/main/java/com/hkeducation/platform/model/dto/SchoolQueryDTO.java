package com.hkeducation.platform.model.dto;

import java.util.List;

/**
 * 學校分頁查詢條件 DTO（v2.9.0 後端分頁）。
 *
 * <p>篩選語義與前端 filterSchools 逐項對齊；空值代表不篩選該項。
 * 參數合法性（頁碼、每頁上限、時段／排序枚舉等）由 Service 層校驗，
 * 非法時拋出業務異常（40001）。</p>
 *
 * @author hk-education-platform team
 */
public class SchoolQueryDTO {

    /** 頁碼（由 0 開始）。 */
    private Integer page;

    /** 每頁數量（上限 50）。 */
    private Integer size;

    /** 校名關鍵字（中文包含或英文不分大小寫包含）。 */
    private String keyword;

    /** 級別（pre_nursery／kindergarten／primary／secondary）。 */
    private String level;

    /** 地區多選（空清單代表不限）。 */
    private List<String> districts;

    /** 小一校網編號（字串比對）。 */
    private String schoolNet;

    /** 校網所屬地區（無校網小學同區納入用）。 */
    private String netDistrict;

    /** 只看參加幼稚園教育計劃（券校）。 */
    private Boolean schemeOnly;

    /** 時段（half-day／full-day，只認幼稚園時段學費）。 */
    private String session;

    /** 全年學費上限（港元，按時段學費判斷）。 */
    private Integer tuitionMax;

    /** 是否包含學費待核實學校。 */
    private Boolean includeUnknownTuition;

    /** 資助種類編碼。 */
    private String funding;

    /** 學生性別。 */
    private String gender;

    /** 宗教背景（none 代表無宗教）。 */
    private String religion;

    /** 教學語言關鍵字（比對授課語言與教學語言文字）。 */
    private String language;

    /** 只看設 N 班學校。 */
    private Boolean hasPreNursery;

    /** 地標名稱（港鐵站／屋苑，查地標映射表）。 */
    private String landmark;

    /** 排序（level／tuition／ratio／name）。 */
    private String sort;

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

    /** @return 校名關鍵字 */
    public String getKeyword() {
        return keyword;
    }

    /** @param keyword 校名關鍵字 */
    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    /** @return 級別 */
    public String getLevel() {
        return level;
    }

    /** @param level 級別 */
    public void setLevel(String level) {
        this.level = level;
    }

    /** @return 地區多選 */
    public List<String> getDistricts() {
        return districts;
    }

    /** @param districts 地區多選 */
    public void setDistricts(List<String> districts) {
        this.districts = districts;
    }

    /** @return 小一校網編號 */
    public String getSchoolNet() {
        return schoolNet;
    }

    /** @param schoolNet 小一校網編號 */
    public void setSchoolNet(String schoolNet) {
        this.schoolNet = schoolNet;
    }

    /** @return 校網所屬地區 */
    public String getNetDistrict() {
        return netDistrict;
    }

    /** @param netDistrict 校網所屬地區 */
    public void setNetDistrict(String netDistrict) {
        this.netDistrict = netDistrict;
    }

    /** @return 是否只看券校 */
    public Boolean getSchemeOnly() {
        return schemeOnly;
    }

    /** @param schemeOnly 是否只看券校 */
    public void setSchemeOnly(Boolean schemeOnly) {
        this.schemeOnly = schemeOnly;
    }

    /** @return 時段 */
    public String getSession() {
        return session;
    }

    /** @param session 時段 */
    public void setSession(String session) {
        this.session = session;
    }

    /** @return 全年學費上限 */
    public Integer getTuitionMax() {
        return tuitionMax;
    }

    /** @param tuitionMax 全年學費上限 */
    public void setTuitionMax(Integer tuitionMax) {
        this.tuitionMax = tuitionMax;
    }

    /** @return 是否包含學費待核實 */
    public Boolean getIncludeUnknownTuition() {
        return includeUnknownTuition;
    }

    /** @param includeUnknownTuition 是否包含學費待核實 */
    public void setIncludeUnknownTuition(Boolean includeUnknownTuition) {
        this.includeUnknownTuition = includeUnknownTuition;
    }

    /** @return 資助種類編碼 */
    public String getFunding() {
        return funding;
    }

    /** @param funding 資助種類編碼 */
    public void setFunding(String funding) {
        this.funding = funding;
    }

    /** @return 學生性別 */
    public String getGender() {
        return gender;
    }

    /** @param gender 學生性別 */
    public void setGender(String gender) {
        this.gender = gender;
    }

    /** @return 宗教背景 */
    public String getReligion() {
        return religion;
    }

    /** @param religion 宗教背景 */
    public void setReligion(String religion) {
        this.religion = religion;
    }

    /** @return 教學語言關鍵字 */
    public String getLanguage() {
        return language;
    }

    /** @param language 教學語言關鍵字 */
    public void setLanguage(String language) {
        this.language = language;
    }

    /** @return 是否只看設 N 班 */
    public Boolean getHasPreNursery() {
        return hasPreNursery;
    }

    /** @param hasPreNursery 是否只看設 N 班 */
    public void setHasPreNursery(Boolean hasPreNursery) {
        this.hasPreNursery = hasPreNursery;
    }

    /** @return 地標名稱 */
    public String getLandmark() {
        return landmark;
    }

    /** @param landmark 地標名稱 */
    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    /** @return 排序方式 */
    public String getSort() {
        return sort;
    }

    /** @param sort 排序方式 */
    public void setSort(String sort) {
        this.sort = sort;
    }

    /**
     * toString：公開查詢條件，可安全輸出。
     *
     * @return 摘要字串
     */
    @Override
    public String toString() {
        return "SchoolQueryDTO[page=" + page + ", size=" + size
                + ", level=" + level + ", sort=" + sort + "]";
    }
}
