package com.hkeducation.platform.common.enums;

/**
 * 家長回報參考學費區間枚舉（每月學費，港幣）。
 *
 * @author hk-education-platform team
 */
public enum FeeRangeEnum {

    /** 1,000 元以下。 */
    UNDER_1000("under-1000", "HK$1,000 以下"),

    /** 1,000 至 2,000 元。 */
    RANGE_1000_2000("1000-2000", "HK$1,000–2,000"),

    /** 2,000 至 3,500 元。 */
    RANGE_2000_3500("2000-3500", "HK$2,000–3,500"),

    /** 3,500 至 5,000 元。 */
    RANGE_3500_5000("3500-5000", "HK$3,500–5,000"),

    /** 5,000 元以上。 */
    OVER_5000("over-5000", "HK$5,000 以上");

    /** 區間編碼。 */
    private final String code;

    /** 區間顯示名稱。 */
    private final String label;

    FeeRangeEnum(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** @return 區間編碼 */
    public String getCode() { return code; }

    /** @return 區間顯示名稱 */
    public String getLabel() { return label; }

    /**
     * 按編碼查找枚舉。
     *
     * @param code 區間編碼
     * @return 對應枚舉，未找到為 null
     */
    public static FeeRangeEnum fromCode(String code) {
        for (FeeRangeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
