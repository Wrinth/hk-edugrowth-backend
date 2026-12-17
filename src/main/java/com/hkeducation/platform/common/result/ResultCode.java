package com.hkeducation.platform.common.result;

/**
 * 統一響應狀態碼枚舉。
 *
 * @author hk-education-platform team
 */
public enum ResultCode {

    /** 成功。 */
    SUCCESS(0, "success"),

    /** 請求參數校驗失敗。 */
    PARAM_INVALID(40001, "請求參數不合法"),

    /** 輸入內容超過字數上限（AI 成本控制）。 */
    INPUT_TOO_LARGE(40002, "輸入內容超過上限"),

    /** 觸發限流。 */
    RATE_LIMITED(42901, "請求過於頻繁，請稍後再試"),

    /** AI 服務不可用（已降級處理時一般不拋出）。 */
    AI_UNAVAILABLE(50301, "AI 服務暫時不可用"),

    /** 系統內部錯誤。 */
    SYSTEM_ERROR(50000, "系統繁忙，請稍後再試");

    /** 狀態碼。 */
    private final int code;

    /** 狀態描述。 */
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 取得狀態碼。
     *
     * @return 狀態碼
     */
    public int getCode() {
        return code;
    }

    /**
     * 取得狀態描述。
     *
     * @return 狀態描述
     */
    public String getMessage() {
        return message;
    }
}
