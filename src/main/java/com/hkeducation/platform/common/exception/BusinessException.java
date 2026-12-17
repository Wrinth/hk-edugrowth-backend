package com.hkeducation.platform.common.exception;

import com.hkeducation.platform.common.result.ResultCode;

import java.io.Serial;

/**
 * 業務異常。攜帶統一狀態碼，由 GlobalExceptionHandler 集中處理。
 *
 * <p>紅線：異常訊息不得包含用戶請求內容（尤其匿名檔案 DTO），避免敏感數據進日誌。</p>
 *
 * @author hk-education-platform team
 */
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 狀態碼枚舉。 */
    private final ResultCode resultCode;

    /**
     * 以狀態碼枚舉建立業務異常。
     *
     * @param resultCode 狀態碼枚舉
     */
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }

    /**
     * 以狀態碼枚舉與自定義描述建立業務異常。
     *
     * @param resultCode 狀態碼枚舉
     * @param message    自定義描述（不得包含敏感數據）
     */
    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }

    /**
     * 取得狀態碼枚舉。
     *
     * @return 狀態碼枚舉
     */
    public ResultCode getResultCode() {
        return resultCode;
    }
}
