package com.hkeducation.platform.job.store;

/**
 * 公共數據發布結果（三態，區分冪等跳過與驗證失敗）。
 *
 * @author hk-education-platform team
 */
public enum PublishResult {

    /** 已發布新版。 */
    PUBLISHED("published"),

    /** 內容與上一版相同，冪等跳過（數據無變，非故障）。 */
    UNCHANGED("unchanged"),

    /** 驗證或序列化失敗，保留舊版。 */
    REJECTED("publish-rejected");

    /** /health 狀態標籤前綴。 */
    private final String label;

    PublishResult(String label) {
        this.label = label;
    }

    /**
     * 取得狀態標籤前綴。
     *
     * @return 標籤前綴
     */
    public String label() {
        return label;
    }
}
