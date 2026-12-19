package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.model.dto.TutoringQueryDTO;
import com.hkeducation.platform.model.vo.TutoringLegacyPageVO;
import com.hkeducation.platform.model.vo.TutoringPageVO;
import com.hkeducation.platform.model.vo.TutoringVO;
import com.hkeducation.platform.service.TutoringQueryService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 持牌補習社公開接口：v2.9.0 分頁輕量卡片加舊版兼容。
 *
 * <p>Controller 只負責收參，篩選邏輯在 Service 層；
 * 具體路徑（page／batch）優先於 /{id}。只保留合法公開資訊，
 * 不儲存用戶個資。</p>
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/public/tutoring")
public class TutoringController {

    /** 補習社查詢服務。 */
    private final TutoringQueryService tutoringQueryService;

    /**
     * 建立接口。
     *
     * @param tutoringQueryService 補習社查詢服務
     */
    public TutoringController(TutoringQueryService tutoringQueryService) {
        this.tutoringQueryService = tutoringQueryService;
    }

    /**
     * 分頁查詢持牌補習社輕量卡片（地區多選）。
     *
     * @param page 頁碼（由 0 開始）
     * @param size 每頁數量（上限 60）
     * @param keyword 名稱關鍵字
     * @param districts 地區多選（逗號分隔）
     * @param category 課程類別
     * @return 分頁結果（total、page、size、totalPages、items）
     */
    @GetMapping("/page")
    public ResponseEntity<Result<TutoringPageVO>> pageTutoring(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String districts,
            @RequestParam(required = false) String category) {
        TutoringQueryDTO query = new TutoringQueryDTO();
        query.setPage(page);
        query.setSize(size);
        query.setKeyword(keyword);
        query.setDistricts(splitCsv(districts));
        query.setCategory(category);
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(tutoringQueryService.page(query)));
    }

    /**
     * 按編號批量查詢補習社全字段（上限 10，保持輸入順序）。
     *
     * @param ids 補習社編號（逗號分隔）
     * @return 補習社 VO 清單（不存在者跳過）
     */
    @GetMapping("/batch")
    public ResponseEntity<Result<List<TutoringVO>>> batchTutoring(
            @RequestParam String ids) {
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(tutoringQueryService.batch(splitCsv(ids))));
    }

    /**
     * 舊版分頁查詢持牌補習社（單一地區、全字段，兼容既有前端）。
     *
     * @param district 地區（可選）
     * @param keyword 名稱關鍵字（可選）
     * @param category 課程類別（可選）
     * @param page 頁碼（由 0 開始）
     * @param size 每頁數量（上限 100，自動夾取）
     * @return 分頁結果（total、page、size、items）
     */
    @GetMapping
    public Result<TutoringLegacyPageVO> listTutoring(
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(tutoringQueryService.legacyPage(
                district, keyword, category, page, size));
    }

    /**
     * 按編號查詢單間持牌補習社（分享直達詳情用）。
     *
     * @param id 補習社編號
     * @return 補習社資料；不存在時 data 為 null
     */
    @GetMapping("/{id}")
    public Result<TutoringVO> getTutoring(@PathVariable String id) {
        return Result.success(tutoringQueryService.detail(id));
    }

    private List<String> splitCsv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    private CacheControl publicCacheControl() {
        return CacheControl.maxAge(300, TimeUnit.SECONDS)
                .staleWhileRevalidate(86400, TimeUnit.SECONDS)
                .cachePublic();
    }
}
