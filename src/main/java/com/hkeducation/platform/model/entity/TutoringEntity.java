package com.hkeducation.platform.model.entity;

import java.util.List;

/**
 * 持牌補習社實體（教育局非正規課程私立學校名單）。
 *
 * @author hk-education-platform team
 */
public class TutoringEntity {

    /** 唯一編號（教育局學校編號加地點標識）。 */
    private String id;

    /** 中文官方名稱。 */
    private String nameZh;

    /** 英文官方名稱。 */
    private String nameEn;

    /** 所屬地區（由地址解析，未能解析為 null）。 */
    private String district;

    /** 詳細地址。 */
    private String addressZh;

    /** 教育局註冊編號。 */
    private String registrationNo;

    /** 課程類別（按校名關鍵字歸類）。 */
    private List<String> courseCategories;

    /** 授課時間（上午／下午／夜校等，合併顯示）。 */
    private String session;

    /** 數據來源。 */
    private String source;

    /** 來源網址。 */
    private String sourceUrl;

    /** 更新日期。 */
    private String updatedAt;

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

    /** @return 數據來源 */
    public String getSource() { return source; }

    /** @param source 數據來源 */
    public void setSource(String source) { this.source = source; }

    /** @return 來源網址 */
    public String getSourceUrl() { return sourceUrl; }

    /** @param sourceUrl 來源網址 */
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    /** @return 更新日期 */
    public String getUpdatedAt() { return updatedAt; }

    /** @param updatedAt 更新日期 */
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
