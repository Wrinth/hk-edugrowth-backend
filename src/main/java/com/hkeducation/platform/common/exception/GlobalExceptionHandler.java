package com.hkeducation.platform.common.exception;

import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.common.result.ResultCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

/**
 * 全局異常處理：統一響應結構，堆疊只進日誌、不回傳前端。
 *
 * <p>紅線：日誌只記錄異常類型與字段名，嚴禁列印請求體內容
 * （AnonymousProfileDTO 等），避免匿名數據留痕。</p>
 *
 * @author hk-education-platform team
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 處理業務異常。
     *
     * @param exception 業務異常
     * @return 統一響應體
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(BusinessException exception) {
        HttpStatus status = exception.getResultCode() == ResultCode.RATE_LIMITED
                ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status)
                .body(Result.fail(exception.getResultCode(), exception.getMessage()));
    }

    /**
     * 處理參數校驗異常，只回傳字段名與校驗訊息，不回傳字段值。
     *
     * @param exception 參數校驗異常
     * @return 統一響應體
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidationException(
            MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(ResultCode.PARAM_INVALID, detail));
    }

    /**
     * 處理查詢參數缺失或類型不符（例如 page 非數字），只回傳參數名。
     *
     * @param exception 參數異常
     * @return 統一響應體
     */
    @ExceptionHandler({MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Result<Void>> handleParameterException(Exception exception) {
        String parameterName = exception instanceof MissingServletRequestParameterException missing
                ? missing.getParameterName()
                : ((MethodArgumentTypeMismatchException) exception).getName();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(ResultCode.PARAM_INVALID,
                        "請求參數不合法：" + parameterName));
    }

    /**
     * 處理請求體不可讀異常（例如含未定義敏感字段被嚴格模式拒絕）。
     *
     * @param exception 請求體解析異常
     * @return 統一響應體
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleNotReadableException(
            HttpMessageNotReadableException exception) {
        LOGGER.warn("Request body rejected: {}", exception.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(ResultCode.PARAM_INVALID, "請求格式不合法或含未定義字段"));
    }

    /**
     * 處理未預期異常。
     *
     * @param exception 未預期異常
     * @return 統一響應體
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception exception) {
        LOGGER.error("Unexpected error: {}", exception.getClass().getSimpleName(), exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ResultCode.SYSTEM_ERROR));
    }

    private String formatFieldError(FieldError fieldError) {
        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
    }
}
