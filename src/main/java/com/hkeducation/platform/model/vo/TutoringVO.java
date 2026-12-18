package com.hkeducation.platform.model.vo;

import java.util.List;
import java.util.Map;

/**
 * 持牌補習社公開資料視圖，附家長匿名回報統計。
 *
 * @author hk-education-platform team
 */
public class TutoringVO {

    /** 唯一編號。 */
    private String id;

    /** 中文官方名稱。 */
    private String nameZh;

    /** 英文官方名稱。 */
    private String nameEn;

    /** 所屬地區。 */
    private String district;

    /** 詳細地址。 */
    private String addressZh;

    /** 教育局註冊編號。 */
    private String registrationNo;

    /** 課程類別。 */
    private List<String> courseCategories;

    /** 授課時間。 */
    private String session;

    /** 參考學費區間回報統計（區間編碼到票數）。 */
    private Map<String, Long> feeRangeVotes;

    /** 熱門教學標籤回報統計（標籤編碼到票數）。 */
    private Map<String, Long> tagVotes;

    /** 回報總數。 */
    private Long feedbackCount;

    /** 深度補充數據（可選，無則 null）。 */
    private TutoringEnrichmentVO enrichment;

    /** @return 唯一編號 */
    public String getId() { return id; }

    /** @param id 唯一編號 */
    public void setId(String id) { this.id = id; }

    /** @return 中文官方名稱 */
    public String getNameZh() { return nameZh; }

    /** @param nameZh 中文官方名稱 */
    public void setNameZh(String nameZh) { this.nameZh = nameZh; }

    /** @return 英文官方名稱 */
    public String getNameEn() { return nameEn; }

    /** @param nameEn 英文官方名稱 */
    public void setNameEn(String nameEn) { this.nameEn = nameEn; }

    /** @return 所屬地區 */
    public String getDistrict() { return district; }

    /** @param district 所屬地區 */
    public void setDistrict(String district) { this.district = district; }

    /** @return 詳細地址 */
    public String getAddressZh() { return addressZh; }

    /** @param addressZh 詳細地址 */
    public void setAddressZh(String addressZh) { this.addressZh = addressZh; }

    /** @return 教育局註冊編號 */
    public String getRegistrationNo() { return registrationNo; }

    /** @param registrationNo 教育局註冊編號 */
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }

    /** @return 課程類別 */
    public List<String> getCourseCategories() { return courseCategories; }

    /** @param courseCategories 課程類別 */
    public void setCourseCategories(List<String> courseCategories) {
        this.courseCategories = courseCategories;
    }

    /** @return 授課時間 */
    public String getSession() { return session; }

    /** @param session 授課時間 */
    public void setSession(String session) { this.session = session; }

    /** @return 參考學費區間回報統計 */
    public Map<String, Long> getFeeRangeVotes() { return feeRangeVotes; }

    /** @param feeRangeVotes 參考學費區間回報統計 */
    public void setFeeRangeVotes(Map<String, Long> feeRangeVotes) {
        this.feeRangeVotes = feeRangeVotes;
    }

    /** @return 熱門教學標籤回報統計 */
    public Map<String, Long> getTagVotes() { return tagVotes; }

    /** @param tagVotes 熱門教學標籤回報統計 */
    public void setTagVotes(Map<String, Long> tagVotes) { this.tagVotes = tagVotes; }

    /** @return 回報總數 */
    public Long getFeedbackCount() { return feedbackCount; }

    /** @param feedbackCount 回報總數 */
    public void setFeedbackCount(Long feedbackCount) { this.feedbackCount = feedbackCount; }

    /** @return 深度補充數據 */
    public TutoringEnrichmentVO getEnrichment() { return enrichment; }

    /** @param enrichment 深度補充數據 */
    public void setEnrichment(TutoringEnrichmentVO enrichment) {
        this.enrichment = enrichment;
    }

    @Override
    public String toString() {
        return "TutoringVO{id=" + id + ", nameZh=" + nameZh + ", district=" + district + "}";
    }
}
