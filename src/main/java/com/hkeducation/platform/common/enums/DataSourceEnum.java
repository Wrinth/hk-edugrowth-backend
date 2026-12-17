package com.hkeducation.platform.common.enums;

/**
 * 公開數據來源枚舉。優先官方開放數據，第三方來源須遵守 robots.txt 與使用條款。
 *
 * @author hk-education-platform team
 */
public enum DataSourceEnum {

    /** 香港教育局（EDB）官方公開數據。 */
    EDB("edb", "香港教育局"),

    /** 資料一線通 DATA.GOV.HK。 */
    DATA_GOV_HK("data-gov-hk", "資料一線通"),

    /** 家庭與學校合作事宜委員會學校概覽（小學／中學）。 */
    CHSC("chsc", "家校會學校概覽"),

    /** JUPAS／院校公布收生數據。 */
    JUPAS("jupas", "JUPAS"),

    /** 合法公開補習資訊與用戶回報（不抓取受保護內容）。 */
    TUTORING_PUBLIC("tutoring-public", "公開補習資訊");

    /** 來源編碼。 */
    private final String code;

    /** 來源描述。 */
    private final String description;

    DataSourceEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 取得來源編碼。
     *
     * @return 來源編碼
     */
    public String getCode() {
        return code;
    }

    /**
     * 取得來源描述。
     *
     * @return 來源描述
     */
    public String getDescription() {
        return description;
    }
}
