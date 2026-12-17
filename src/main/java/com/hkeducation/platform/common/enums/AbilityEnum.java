package com.hkeducation.platform.common.enums;

/**
 * 五維能力枚舉，與前端雷達圖字段保持一致。
 *
 * @author hk-education-platform team
 */
public enum AbilityEnum {

    /** 學術。 */
    ACADEMIC("academic", "學術", "Academics"),

    /** 語言。 */
    LANGUAGE("language", "語言", "Languages"),

    /** 體藝。 */
    ARTS_SPORTS("artsSports", "體藝", "Arts & Sports"),

    /** STEM。 */
    STEM("stem", "STEM", "STEM"),

    /** 社會服務。 */
    SERVICE("service", "社會服務", "Community Service");

    /** 能力編碼。 */
    private final String code;

    /** 中文名稱。 */
    private final String chineseName;

    /** 英文名稱。 */
    private final String englishName;

    AbilityEnum(String code, String chineseName, String englishName) {
        this.code = code;
        this.chineseName = chineseName;
        this.englishName = englishName;
    }

    /**
     * 取得能力編碼。
     *
     * @return 能力編碼
     */
    public String getCode() {
        return code;
    }

    /**
     * 取得中文名稱。
     *
     * @return 中文名稱
     */
    public String getChineseName() {
        return chineseName;
    }

    /**
     * 取得英文名稱。
     *
     * @return 英文名稱
     */
    public String getEnglishName() {
        return englishName;
    }
}
