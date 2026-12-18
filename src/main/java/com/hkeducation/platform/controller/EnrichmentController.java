package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.model.dto.SchoolEnrichmentDTO;
import com.hkeducation.platform.model.dto.TutoringEnrichmentDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

/**
 * 深度補充數據批量更新接口（內部使用）。
 * 必須校驗 X-Enrichment-Key 對比環境變數 ENRICHMENT_API_KEY；
 * 未配置密鑰時一律拒絕寫入。
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/internal")
public class EnrichmentController {

    /** 單批上限。 */
    private static final int MAX_BATCH = 200;

    /** 補充數據儲存。 */
    private final EnrichmentStore store;

    /** 應用配置。 */
    private final AppProperties properties;

    /**
     * 建立接口。
     *
     * @param store      補充數據儲存
     * @param properties 應用配置
     */
    public EnrichmentController(EnrichmentStore store, AppProperties properties) {
        this.store = store;
        this.properties = properties;
    }

    /**
     * 批量合併學校深度補充數據（冪等）。
     *
     * @param key   請求頭密鑰
     * @param items 更新項清單
     * @return 處理項數
     */
    @PostMapping("/schools/enrichment/batch")
    public Result<Map<String, Integer>> batchSchools(
            @RequestHeader(value = "X-Enrichment-Key", required = false) String key,
            @Valid @RequestBody List<SchoolEnrichmentDTO> items) {
        verifyKey(key);
        verifyBatch(items);
        return Result.success(Map.of("updated", store.mergeSchools(items)));
    }

    /**
     * 批量合併補習社深度補充數據（冪等）。
     *
     * @param key   請求頭密鑰
     * @param items 更新項清單
     * @return 處理項數
     */
    @PostMapping("/tutoring/enrichment/batch")
    public Result<Map<String, Integer>> batchTutoring(
            @RequestHeader(value = "X-Enrichment-Key", required = false) String key,
            @Valid @RequestBody List<TutoringEnrichmentDTO> items) {
        verifyKey(key);
        verifyBatch(items);
        return Result.success(Map.of("updated", store.mergeTutoring(items)));
    }

    private void verifyKey(String key) {
        String expected = properties.getDataSync().getEnrichmentApiKey();
        if (expected == null || expected.isBlank() || key == null
                || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                        key.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "未授權的補充數據寫入");
        }
    }

    private void verifyBatch(List<?> items) {
        if (items == null || items.isEmpty() || items.size() > MAX_BATCH) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "批量數量不合法");
        }
    }
}
