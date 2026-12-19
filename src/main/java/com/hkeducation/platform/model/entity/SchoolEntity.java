package com.hkeducation.platform.model.entity;

import java.io.Serial;
import java.io.Serializable;

/**
 * 學校公開數據 Entity：外部公開數據清洗後的標準化模型。
 *
 * <p>只承載公開數據，不含任何用戶私人資料；對外接口須轉換為 VO 後才可輸出。</p>
 *
 * @author hk-education-platform team
 */
public class SchoolEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 學校唯一編號（來源系統編號，冪等鍵組成部分）。 */
    private String id;

    /** 學校中文名稱。 */
    private String nameZh;

    /** 學校級別編碼，見 StageEnum。 */
    private String level;

    /** 所屬地區。 */
    private String district;

    /** 校網（小學適用，其餘為 null）。 */
    private String schoolNet;

    /** 資助類別編碼。 */
    private String fundingType;

    /** 每年學費（港元，未公開為 null，禁止以 0 冒充未知）。 */
    private Integer annualTuitionHkd;

    /** 師生比例（每名教師對應學生數，未公開為 null）。 */
    private Double studentTeacherRatio;

    /** 數據來源編碼，見 DataSourceEnum。 */
    private String source;

    /** 數據更新日期（yyyy-MM-dd）。 */
    private String updatedAt;

    /** 學校英文名稱。 */
    private String nameEn;

    /** 學校中文地址。 */
    private String addressZh;

    /** 經度。 */
    private Double longitude;

    /** 緯度。 */
    private Double latitude;

    /** 授課時間（全日／上午／下午）。 */
    private String session;

    /** 就讀學生性別。 */
    private String gender;

    /** 宗教。 */
    private String religion;

    /** 學校網頁。 */
    private String website;

    /** 學校類別（官方中文類別）。 */
    private String category;

    /** 是否參加幼稚園教育計劃（幼稚園適用）。 */
    private Boolean joinsKindergartenEducationScheme;

    /** 半日班全年學費（港元，未公開為 null）。 */
    private Integer tuitionHalfDayHkd;

    /** 全日班全年學費（港元，未公開為 null）。 */
    private Integer tuitionFullDayHkd;

    /** 數據來源地址。 */
    private String sourceUrl;

    /** 官方概覽批量欄位（教育局／家校會公開數據，深度種子讀取時覆蓋）。 */
    private com.hkeducation.platform.model.vo.SchoolEnrichmentVO officialProfile;

    /** @return 學校唯一編號 */
    public String getId() {
        return id;
    }

    /** @param id 學校唯一編號 */
    public void setId(String id) {
        this.id = id;
    }

    /** @return 學校中文名稱 */
    public String getNameZh() {
        return nameZh;
    }

    /** @param nameZh 學校中文名稱 */
    public void setNameZh(String nameZh) {
        this.nameZh = nameZh;
    }

    /** @return 學校級別編碼 */
    public String getLevel() {
        return level;
    }

    /** @param level 學校級別編碼 */
    public void setLevel(String level) {
        this.level = level;
    }

    /** @return 所屬地區 */
    public String getDistrict() {
        return district;
    }

    /** @param district 所屬地區 */
    public void setDistrict(String district) {
        this.district = district;
    }

    /** @return 校網 */
    public String getSchoolNet() {
        return schoolNet;
    }

    /** @param schoolNet 校網 */
    public void setSchoolNet(String schoolNet) {
        this.schoolNet = schoolNet;
    }

    /** @return 資助類別編碼 */
    public String getFundingType() {
        return fundingType;
    }

    /** @param fundingType 資助類別編碼 */
    public void setFundingType(String fundingType) {
        this.fundingType = fundingType;
    }

    /** @return 每年學費（港元） */
    public Integer getAnnualTuitionHkd() {
        return annualTuitionHkd;
    }

    /** @param annualTuitionHkd 每年學費（港元） */
    public void setAnnualTuitionHkd(Integer annualTuitionHkd) {
        this.annualTuitionHkd = annualTuitionHkd;
    }

    /** @return 師生比例 */
    public Double getStudentTeacherRatio() {
        return studentTeacherRatio;
    }

    /** @param studentTeacherRatio 師生比例 */
    public void setStudentTeacherRatio(Double studentTeacherRatio) {
        this.studentTeacherRatio = studentTeacherRatio;
    }

    /** @return 數據來源編碼 */
    public String getSource() {
        return source;
    }

    /** @param source 數據來源編碼 */
    public void setSource(String source) {
        this.source = source;
    }

    /** @return 數據更新日期 */
    public String getUpdatedAt() {
        return updatedAt;
    }

    /** @param updatedAt 數據更新日期 */
    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** @return 學校英文名稱 */
    public String getNameEn() {
        return nameEn;
    }

    /** @param nameEn 學校英文名稱 */
    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    /** @return 學校中文地址 */
    public String getAddressZh() {
        return addressZh;
    }

    /** @param addressZh 學校中文地址 */
    public void setAddressZh(String addressZh) {
        this.addressZh = addressZh;
    }

    /** @return 經度 */
    public Double getLongitude() {
        return longitude;
    }

    /** @param longitude 經度 */
    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    /** @return 緯度 */
    public Double getLatitude() {
        return latitude;
    }

    /** @param latitude 緯度 */
    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    /** @return 授課時間（全日／上午／下午） */
    public String getSession() {
        return session;
    }

    /** @param session 授課時間（全日／上午／下午） */
    public void setSession(String session) {
        this.session = session;
    }

    /** @return 就讀學生性別 */
    public String getGender() {
        return gender;
    }

    /** @param gender 就讀學生性別 */
    public void setGender(String gender) {
        this.gender = gender;
    }

    /** @return 宗教 */
    public String getReligion() {
        return religion;
    }

    /** @param religion 宗教 */
    public void setReligion(String religion) {
        this.religion = religion;
    }

    /** @return 學校網頁 */
    public String getWebsite() {
        return website;
    }

    /** @param website 學校網頁 */
    public void setWebsite(String website) {
        this.website = website;
    }

    /** @return 學校類別（官方中文類別） */
    public String getCategory() {
        return category;
    }

    /** @param category 學校類別（官方中文類別） */
    public void setCategory(String category) {
        this.category = category;
    }

    /** @return 是否參加幼稚園教育計劃（幼稚園適用） */
    public Boolean getJoinsKindergartenEducationScheme() {
        return joinsKindergartenEducationScheme;
    }

    /** @param joinsKindergartenEducationScheme 是否參加幼稚園教育計劃（幼稚園適用） */
    public void setJoinsKindergartenEducationScheme(Boolean joinsKindergartenEducationScheme) {
        this.joinsKindergartenEducationScheme = joinsKindergartenEducationScheme;
    }

    /** @return 半日班全年學費（港元，未公開為 null） */
    public Integer getTuitionHalfDayHkd() {
        return tuitionHalfDayHkd;
    }

    /** @param tuitionHalfDayHkd 半日班全年學費（港元，未公開為 null） */
    public void setTuitionHalfDayHkd(Integer tuitionHalfDayHkd) {
        this.tuitionHalfDayHkd = tuitionHalfDayHkd;
    }

    /** @return 全日班全年學費（港元，未公開為 null） */
    public Integer getTuitionFullDayHkd() {
        return tuitionFullDayHkd;
    }

    /** @param tuitionFullDayHkd 全日班全年學費（港元，未公開為 null） */
    public void setTuitionFullDayHkd(Integer tuitionFullDayHkd) {
        this.tuitionFullDayHkd = tuitionFullDayHkd;
    }

    /** @return 數據來源地址 */
    public String getSourceUrl() {
        return sourceUrl;
    }

    /** @param sourceUrl 數據來源地址 */
    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    /** @return 官方概覽批量欄位 */
    public com.hkeducation.platform.model.vo.SchoolEnrichmentVO getOfficialProfile() {
        return officialProfile;
    }

    /** @param officialProfile 官方概覽批量欄位 */
    public void setOfficialProfile(
            com.hkeducation.platform.model.vo.SchoolEnrichmentVO officialProfile) {
        this.officialProfile = officialProfile;
    }
}
