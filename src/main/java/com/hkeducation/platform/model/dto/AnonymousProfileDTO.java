package com.hkeducation.platform.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 匿名學生檔案 DTO：前端模組 C 組裝的去識別化數據。
 *
 * <p>隱私紅線：本 DTO 不含代號、真實姓名、電話、照片等敏感字段；
 * Jackson 嚴格模式會拒絕任何未定義字段。嚴禁把本物件列印到日誌
 * （包括 toString），用完即銷毀、不落庫。</p>
 *
 * @author hk-education-platform team
 */
public class AnonymousProfileDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 數據結構版本。 */
    @Min(value = 1, message = "schemaVersion 不合法")
    @Max(value = 10, message = "schemaVersion 不合法")
    private Integer schemaVersion;

    /** 學生階段編碼，見 StageEnum。 */
    @NotBlank(message = "stage 不可為空")
    @Pattern(regexp = "pre_nursery|kindergarten|primary|secondary", message = "stage 不合法")
    private String stage;

    /** 所屬地區（選填）。 */
    @Size(max = 20, message = "district 過長")
    private String district;

    /** 校網（選填）。 */
    @Size(max = 10, message = "schoolNet 過長")
    private String schoolNet;

    /** 升學目標描述（選填）。 */
    @Size(max = 30, message = "target 過長")
    private String target;

    /** 五維能力分數。 */
    @Valid
    @NotNull(message = "abilities 不可為空")
    private AbilityScoresDTO abilities;

    /** 成績與獎項記錄（最多 30 項）。 */
    @Valid
    @Size(max = 30, message = "records 數量超過上限")
    private List<AchievementRecordDTO> records;

    /** 追蹤學校名稱清單（最多 10 間）。 */
    @Size(max = 10, message = "trackedSchools 數量超過上限")
    private List<@Size(max = 60, message = "學校名稱過長") String> trackedSchools;

    /** @return 數據結構版本 */
    public Integer getSchemaVersion() {
        return schemaVersion;
    }

    /** @param schemaVersion 數據結構版本 */
    public void setSchemaVersion(Integer schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    /** @return 學生階段編碼 */
    public String getStage() {
        return stage;
    }

    /** @param stage 學生階段編碼 */
    public void setStage(String stage) {
        this.stage = stage;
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

    /** @return 升學目標描述 */
    public String getTarget() {
        return target;
    }

    /** @param target 升學目標描述 */
    public void setTarget(String target) {
        this.target = target;
    }

    /** @return 五維能力分數 */
    public AbilityScoresDTO getAbilities() {
        return abilities;
    }

    /** @param abilities 五維能力分數 */
    public void setAbilities(AbilityScoresDTO abilities) {
        this.abilities = abilities;
    }

    /** @return 成績與獎項記錄 */
    public List<AchievementRecordDTO> getRecords() {
        return records;
    }

    /** @param records 成績與獎項記錄 */
    public void setRecords(List<AchievementRecordDTO> records) {
        this.records = records;
    }

    /** @return 追蹤學校名稱清單 */
    public List<String> getTrackedSchools() {
        return trackedSchools;
    }

    /** @param trackedSchools 追蹤學校名稱清單 */
    public void setTrackedSchools(List<String> trackedSchools) {
        this.trackedSchools = trackedSchools;
    }

    /**
     * 安全 toString：只輸出類名，嚴禁輸出字段內容，避免匿名數據進日誌。
     *
     * @return 類名字符串
     */
    @Override
    public String toString() {
        return "AnonymousProfileDTO[content hidden for privacy]";
    }

    /**
     * 五維能力分數 DTO（每維 0–100）。
     */
    public static class AbilityScoresDTO implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 學術分數。 */
        @Min(value = 0, message = "academic 須介乎 0 至 100")
        @Max(value = 100, message = "academic 須介乎 0 至 100")
        @NotNull(message = "academic 不可為空")
        private Integer academic;

        /** 語言分數。 */
        @Min(value = 0, message = "language 須介乎 0 至 100")
        @Max(value = 100, message = "language 須介乎 0 至 100")
        @NotNull(message = "language 不可為空")
        private Integer language;

        /** 體藝分數。 */
        @Min(value = 0, message = "artsSports 須介乎 0 至 100")
        @Max(value = 100, message = "artsSports 須介乎 0 至 100")
        @NotNull(message = "artsSports 不可為空")
        private Integer artsSports;

        /** STEM 分數。 */
        @Min(value = 0, message = "stem 須介乎 0 至 100")
        @Max(value = 100, message = "stem 須介乎 0 至 100")
        @NotNull(message = "stem 不可為空")
        private Integer stem;

        /** 社會服務分數。 */
        @Min(value = 0, message = "service 須介乎 0 至 100")
        @Max(value = 100, message = "service 須介乎 0 至 100")
        @NotNull(message = "service 不可為空")
        private Integer service;

        /** @return 學術分數 */
        public Integer getAcademic() {
            return academic;
        }

        /** @param academic 學術分數 */
        public void setAcademic(Integer academic) {
            this.academic = academic;
        }

        /** @return 語言分數 */
        public Integer getLanguage() {
            return language;
        }

        /** @param language 語言分數 */
        public void setLanguage(Integer language) {
            this.language = language;
        }

        /** @return 體藝分數 */
        public Integer getArtsSports() {
            return artsSports;
        }

        /** @param artsSports 體藝分數 */
        public void setArtsSports(Integer artsSports) {
            this.artsSports = artsSports;
        }

        /** @return STEM 分數 */
        public Integer getStem() {
            return stem;
        }

        /** @param stem STEM 分數 */
        public void setStem(Integer stem) {
            this.stem = stem;
        }

        /** @return 社會服務分數 */
        public Integer getService() {
            return service;
        }

        /** @param service 社會服務分數 */
        public void setService(Integer service) {
            this.service = service;
        }

        /**
         * toString：五維分數不含個人識別資料，可安全輸出。
         *
         * @return 分數字串
         */
        @Override
        public String toString() {
            return "AbilityScoresDTO[academic=" + academic + ", language=" + language
                    + ", artsSports=" + artsSports + ", stem=" + stem
                    + ", service=" + service + "]";
        }
    }

    /**
     * 成績與獎項記錄 DTO。
     */
    public static class AchievementRecordDTO implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 記錄標題。 */
        @NotBlank(message = "記錄標題不可為空")
        @Size(max = 80, message = "記錄標題過長")
        private String title;

        /** 記錄類別編碼，見 AbilityEnum。 */
        @Pattern(regexp = "academic|language|artsSports|stem|service", message = "記錄類別不合法")
        private String category;

        /** 記錄日期（yyyy-MM-dd，選填）。 */
        @Pattern(regexp = "^$|\\d{4}-\\d{2}-\\d{2}", message = "記錄日期格式不合法")
        private String date;

        /** @return 記錄標題 */
        public String getTitle() {
            return title;
        }

        /** @param title 記錄標題 */
        public void setTitle(String title) {
            this.title = title;
        }

        /** @return 記錄類別編碼 */
        public String getCategory() {
            return category;
        }

        /** @param category 記錄類別編碼 */
        public void setCategory(String category) {
            this.category = category;
        }

        /** @return 記錄日期 */
        public String getDate() {
            return date;
        }

        /** @param date 記錄日期 */
        public void setDate(String date) {
            this.date = date;
        }

        /**
         * 安全 toString：不輸出記錄標題，避免個人資訊進日誌。
         *
         * @return 類名字符串
         */
        @Override
        public String toString() {
            return "AchievementRecordDTO[content hidden for privacy]";
        }
    }
}
