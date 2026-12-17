package com.hkeducation.platform.common.result;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * 統一響應體。所有接口一律返回此結構，禁止直接返回 Entity。
 *
 * @param <T> 數據類型
 * @author hk-education-platform team
 */
public class Result<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 狀態碼，0 表示成功。 */
    private final int code;

    /** 狀態描述。 */
    private final String message;

    /** 業務數據，失敗時為 null。 */
    private final T data;

    /** 響應時間戳（ISO-8601）。 */
    private final String timestamp;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = Instant.now().toString();
    }

    /**
     * 成功響應。
     *
     * @param data 業務數據
     * @param <T>  數據類型
     * @return 統一響應體
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /**
     * 失敗響應。
     *
     * @param resultCode 狀態碼枚舉
     * @param <T>        數據類型
     * @return 統一響應體
     */
    public static <T> Result<T> fail(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /**
     * 失敗響應（自定義描述，描述不得包含敏感數據）。
     *
     * @param resultCode 狀態碼枚舉
     * @param message    自定義描述
     * @param <T>        數據類型
     * @return 統一響應體
     */
    public static <T> Result<T> fail(ResultCode resultCode, String message) {
        return new Result<>(resultCode.getCode(), message, null);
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

    /**
     * 取得業務數據。
     *
     * @return 業務數據
     */
    public T getData() {
        return data;
    }

    /**
     * 取得響應時間戳。
     *
     * @return ISO-8601 時間戳
     */
    public String getTimestamp() {
        return timestamp;
    }
}
