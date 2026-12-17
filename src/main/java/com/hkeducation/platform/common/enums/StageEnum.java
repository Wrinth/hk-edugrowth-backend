package com.hkeducation.platform.common.enums;

import java.util.Arrays;

/**
 * 學生階段強類型枚舉，與前端 level 字段保持一致。
 *
 * @author hk-education-platform team
 */
public enum StageEnum {

    /** 學前班 N 班。 */
    PRE_NURSERY("pre_nursery", "學前班"),

    /** 幼稚園 K1–K3。 */
    KINDERGARTEN("kindergarten", "幼稚園"),

    /** 小學。 */
    PRIMARY("primary", "小學"),

    /** 中學。 */
    SECONDARY("secondary", "中學");

    /** 階段編碼（與前端 JSON 一致）。 */
    private final String code;

    /** 階段中文描述。 */
    private final String description;

    StageEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 按編碼查找階段。
     *
     * @param code 階段編碼
     * @return 對應枚舉，找不到時返回 null
     */
    public static StageEnum fromCode(String code) {
        return Arrays.stream(values())
                .filter(stage -> stage.code.equals(code))
                .findFirst()
                .orElse(null);
    }

    /**
     * 取得階段編碼。
     *
     * @return 階段編碼
     */
    public String getCode() {
        return code;
    }

    /**
     * 取得階段中文描述。
     *
     * @return 中文描述
     */
    public String getDescription() {
        return description;
    }
}
