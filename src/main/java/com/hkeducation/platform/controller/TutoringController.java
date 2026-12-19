package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.common.enums.FeeRangeEnum;
import com.hkeducation.platform.common.enums.TeachingTagEnum;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.ratelimit.IpRateLimiter;
import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.job.store.TutoringStore;
import com.hkeducation.platform.model.dto.TutoringFeedbackDTO;
import com.hkeducation.platform.model.entity.TutoringEntity;
import com.hkeducation.platform.model.vo.TutoringVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 持牌補習社公開接口與匿名結構化回報接口。
 *
 * <p>回報僅接受預設枚舉選項（嚴禁自由文字），單 IP 限流防刷，
 * 後端只累加計數器，絕不儲存用戶個資。</p>
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/public/tutoring")
public class TutoringController {

    /** 分頁大小上限。 */
    private static final int MAX_PAGE_SIZE = 100;

    /** 發布存儲。 */
    private final TutoringStore store;

    /** IP 限流器。 */
    private final IpRateLimiter ipRateLimiter;

    /** 應用配置。 */
    private final AppProperties properties;

    /** 深度補充數據儲存（雙層合併）。 */
    private final EnrichmentStore enrichmentStore;

    /**
     * 建立接口。
     *
     * @param store         發布存儲
     * @param ipRateLimiter IP 限流器
     * @param properties    應用配置
     * @param enrichmentStore 深度補充數據儲存
     */
    public TutoringController(TutoringStore store, IpRateLimiter ipRateLimiter,
                              AppProperties properties, EnrichmentStore enrichmentStore) {
        this.store = store;
        this.ipRateLimiter = ipRateLimiter;
        this.properties = properties;
        this.enrichmentStore = enrichmentStore;
    }

    /**
     * 分頁查詢持牌補習社（支援地區與關鍵字篩選）。
     *
     * @param district 地區（可選）
     * @param keyword  校名關鍵字（可選）
     * @param page     頁碼（由 0 開始）
     * @param size     每頁數量（上限 100）
     * @return 分頁結果（total、page、size、items）
     */
    @GetMapping
    public Result<Map<String, Object>> listTutoring(
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        List<TutoringEntity> filtered = store.currentTutoring().stream()
                .filter(entity -> district == null || district.isBlank()
                        || district.equals(entity.getDistrict()))
                .filter(entity -> keyword == null || keyword.isBlank()
                        || entity.getNameZh().contains(keyword)
                        || (entity.getNameEn() != null
                                && entity.getNameEn().toLowerCase()
                                        .contains(keyword.toLowerCase())))
                .filter(entity -> category == null || category.isBlank()
                        || (entity.getCourseCategories() != null
                                && entity.getCourseCategories().contains(category)))
                .toList();
        int fromIndex = Math.min(safePage * safeSize, filtered.size());
        int toIndex = Math.min(fromIndex + safeSize, filtered.size());
        List<TutoringVO> items = filtered.subList(fromIndex, toIndex).stream()
                .map(this::toVo)
                .toList();
        return Result.success(Map.of(
                "total", filtered.size(),
                "page", safePage,
                "size", safeSize,
                "items", items));
    }

    /**
     * 按編號查詢單間持牌補習社（分享直達詳情用）。
     *
     * @param id 補習社編號
     * @return 補習社資料；不存在時 data 為 null
     */
    @GetMapping("/{id}")
    public Result<TutoringVO> getTutoring(@PathVariable String id) {
        return Result.success(store.currentTutoring().stream()
                .filter(entity -> entity.getId().equals(id))
                .findFirst().map(this::toVo).orElse(null));
    }

    private TutoringVO toVo(TutoringEntity entity) {
        TutoringVO vo = new TutoringVO();
        vo.setId(entity.getId());
        vo.setNameZh(entity.getNameZh());
        vo.setNameEn(entity.getNameEn());
        vo.setDistrict(entity.getDistrict());
        vo.setAddressZh(entity.getAddressZh());
        vo.setRegistrationNo(entity.getRegistrationNo());
        vo.setCourseCategories(entity.getCourseCategories());
        vo.setSession(entity.getSession());
        vo.setFeeRangeVotes(store.feedbackVotes(entity.getId(), "fee:"));
        vo.setTagVotes(store.feedbackVotes(entity.getId(), "tag:"));
        vo.setFeedbackCount(store.feedbackCount(entity.getId()));
        vo.setEnrichment(enrichmentStore.tutoringEnrichment(entity.getId()));
        return vo;
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (properties.getAi().isTrustForwardedFor()) {
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                return forwardedFor.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
