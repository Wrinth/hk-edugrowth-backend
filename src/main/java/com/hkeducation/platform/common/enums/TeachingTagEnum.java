package com.hkeducation.platform.common.enums;

/**
 * 家長回報中性教學風格標籤枚舉（預設選項，杜絕自由文字誹謗風險）。
 *
 * @author hk-education-platform team
 */
public enum TeachingTagEnum {

    /** 小班教學。 */
    SMALL_CLASS("small-class", "小班教學"),

    /** 操練試題。 */
    EXAM_DRILL("exam-drill", "操練試題"),

    /** 概念理解。 */
    CONCEPT_BASED("concept-based", "概念理解"),

    /** 功課輔導。 */
    HOMEWORK_SUPPORT("homework-support", "功課輔導"),

    /** 互動活潑。 */
    INTERACTIVE("interactive", "互動活潑"),

    /** 嚴謹紀律。 */
    DISCIPLINED("disciplined", "嚴謹紀律"),

    /** 個別跟進。 */
    PERSONAL_FOLLOWUP("personal-followup", "個別跟進"),

    /** 網上授課。 */
    ONLINE("online", "網上授課");

    /** 標籤編碼。 */
    private final String code;

    /** 標籤顯示名稱。 */
    private final String label;

    TeachingTagEnum(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** @return 標籤編碼 */
    public String getCode() { return code; }

    /** @return 標籤顯示名稱 */
    public String getLabel() { return label; }

    /**
     * 按編碼查找枚舉。
     *
     * @param code 標籤編碼
     * @return 對應枚舉，未找到為 null
     */
    public static TeachingTagEnum fromCode(String code) {
        for (TeachingTagEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
