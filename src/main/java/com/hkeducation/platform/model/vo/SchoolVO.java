package com.hkeducation.platform.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.hkeducation.platform.model.entity.SchoolEntity;

import java.io.Serial;
import java.io.Serializable;

/**
 * 學校公開數據 VO（前端展示用）。
 *
 * @author hk-education-platform team
 */
public class SchoolVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 學校唯一編號。 */
    private String id;

    /** 學校中文名稱。 */
    private String nameZh;

    /** 學校級別編碼。 */
    private String level;

    /** 所屬地區。 */
    private String district;

    /** 校網。 */
    private String schoolNet;

    /** 資助類別編碼。 */
    private String fundingType;

    /** 每年學費（港元，未公開為 null）。 */
    private Integer annualTuitionHkd;

    /** 師生比例（未公開為 null）。 */
    private Double studentTeacherRatio;

    /** 數據來源編碼。 */
    private String source;

    /** 數據更新日期。 */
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

    /** 有效補充數據：官方概覽批量欄位為底，深度種子覆蓋（無則 null）。 */
    private SchoolEnrichmentVO enrichment;

    /** 是否已有人工挖掘深度資料（種子）。 */
    private Boolean deepData;

    /** 詳情比較統計（v2.9.0 詳情接口專用，其他接口不輸出此欄位）。 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private SchoolDetailStatsVO detailStats;

    /**
     * 由 Entity 轉換為 VO（轉換集中管理，禁止 Entity 直接出接口）。
     *
     * @param entity 學校 Entity
     * @return 學校 VO
     */
    public static SchoolVO fromEntity(SchoolEntity entity) {
        SchoolVO vo = new SchoolVO();
        vo.setId(entity.getId());
        vo.setNameZh(entity.getNameZh());
        vo.setLevel(entity.getLevel());
        vo.setDistrict(entity.getDistrict());
        vo.setSchoolNet(entity.getSchoolNet());
        vo.setFundingType(entity.getFundingType());
        vo.setAnnualTuitionHkd(entity.getAnnualTuitionHkd());
        vo.setStudentTeacherRatio(entity.getStudentTeacherRatio());
        vo.setSource(entity.getSource());
        vo.setUpdatedAt(entity.getUpdatedAt());
        vo.setNameEn(entity.getNameEn());
        vo.setAddressZh(entity.getAddressZh());
        vo.setLongitude(entity.getLongitude());
        vo.setLatitude(entity.getLatitude());
        vo.setSession(entity.getSession());
        vo.setGender(entity.getGender());
        vo.setReligion(entity.getReligion());
        vo.setWebsite(entity.getWebsite());
        vo.setCategory(entity.getCategory());
        vo.setJoinsKindergartenEducationScheme(entity.getJoinsKindergartenEducationScheme());
        vo.setTuitionHalfDayHkd(entity.getTuitionHalfDayHkd());
        vo.setTuitionFullDayHkd(entity.getTuitionFullDayHkd());
        vo.setSourceUrl(entity.getSourceUrl());
        return vo;
    }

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

    /** @return 深度補充數據 */
    public SchoolEnrichmentVO getEnrichment() {
        return enrichment;
    }

    /** @param enrichment 深度補充數據 */
    public void setEnrichment(SchoolEnrichmentVO enrichment) {
        this.enrichment = enrichment;
    }

    /**
     * toString：學校公開數據，可安全輸出。
     *
     * @return 摘要字串
     */
    @Override
    public String toString() {
        return "SchoolVO[id=" + id + ", nameZh=" + nameZh + ", level=" + level + "]";
    }

    /** @return 是否已有人工挖掘深度資料 */
    public Boolean getDeepData() {
        return deepData;
    }

    /** @param deepData 是否已有人工挖掘深度資料 */
    public void setDeepData(Boolean deepData) {
        this.deepData = deepData;
    }

    /** @return 詳情比較統計（非詳情接口為 null） */
    public SchoolDetailStatsVO getDetailStats() {
        return detailStats;
    }

    /** @param detailStats 詳情比較統計 */
    public void setDetailStats(SchoolDetailStatsVO detailStats) {
        this.detailStats = detailStats;
    }
}
