package com.hkeducation.platform.service.impl;

import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.job.store.TutoringStore;
import com.hkeducation.platform.model.dto.TutoringQueryDTO;
import com.hkeducation.platform.model.entity.TutoringEntity;
import com.hkeducation.platform.model.vo.TutoringCardVO;
import com.hkeducation.platform.model.vo.TutoringEnrichmentSummaryVO;
import com.hkeducation.platform.model.vo.TutoringEnrichmentVO;
import com.hkeducation.platform.model.vo.TutoringLegacyPageVO;
import com.hkeducation.platform.model.vo.TutoringPageVO;
import com.hkeducation.platform.model.vo.TutoringVO;
import com.hkeducation.platform.service.TutoringQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 持牌補習社公開數據查詢服務實作（v2.9.0 後端分頁）。
 *
 * <p>新分頁接口支援地區多選並回輕量卡片（不含家長回報票數）；
 * 舊版接口保持單一地區、全字段與頁碼夾取行為兼容。
 * 數據只讀記憶體快照與種子，不落庫、不記錄查詢內容。</p>
 *
 * @author hk-education-platform team
 */
@Service
public class TutoringQueryServiceImpl implements TutoringQueryService {

    /** 新分頁接口每頁上限。 */
    private static final int MAX_PAGE_SIZE = 60;

    /** 舊版分頁每頁上限（兼容既有行為）。 */
    private static final int LEGACY_MAX_PAGE_SIZE = 100;

    /** 預設頁碼。 */
    private static final int DEFAULT_PAGE = 0;

    /** 預設每頁數量。 */
    private static final int DEFAULT_PAGE_SIZE = 20;

    /** 批量查詢編號上限。 */
    private static final int MAX_BATCH_SIZE = 10;

    /** 目前生效補習社快照供應者。 */
    private final Supplier<List<TutoringEntity>> tutoringSupplier;

    /** 深度種子查詢（按補習社編號）。 */
    private final Function<String, TutoringEnrichmentVO> enrichmentLookup;

    /** 家長回報票數查詢（編號加前綴，全字段 VO 用）。 */
    private final BiFunction<String, String, Map<String, Long>> feedbackVotes;

    /** 家長回報總數查詢（全字段 VO 用）。 */
    private final Function<String, Long> feedbackCount;

    /**
     * 建立查詢服務（Spring 注入）。
     *
     * @param store 發布存儲
     * @param enrichmentStore 深度補充數據儲存
     */
    @Autowired
    public TutoringQueryServiceImpl(TutoringStore store, EnrichmentStore enrichmentStore) {
        this(store::currentTutoring, enrichmentStore::tutoringEnrichment,
                store::feedbackVotes, store::feedbackCount);
    }

    /**
     * 建立查詢服務（測試注入合成數據用）。
     *
     * @param tutoringSupplier 補習社清單供應者
     * @param enrichmentLookup 深度種子查詢
     * @param feedbackVotes 家長回報票數查詢
     * @param feedbackCount 家長回報總數查詢
     */
    TutoringQueryServiceImpl(Supplier<List<TutoringEntity>> tutoringSupplier,
                             Function<String, TutoringEnrichmentVO> enrichmentLookup,
                             BiFunction<String, String, Map<String, Long>> feedbackVotes,
                             Function<String, Long> feedbackCount) {
        this.tutoringSupplier = tutoringSupplier;
        this.enrichmentLookup = enrichmentLookup;
        this.feedbackVotes = feedbackVotes;
        this.feedbackCount = feedbackCount;
    }

    @Override
    public TutoringPageVO page(TutoringQueryDTO query) {
        if (query == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "查詢條件不可為空");
        }
        int page = query.getPage() == null ? DEFAULT_PAGE : query.getPage();
        int size = query.getSize() == null ? DEFAULT_PAGE_SIZE : query.getSize();
        if (page < 0) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "page 不可小於 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "size 必須為 1 至 " + MAX_PAGE_SIZE);
        }
        Set<String> districts = normalizeDistricts(query.getDistricts());
        String keyword = trimToNull(query.getKeyword());
        String category = trimToNull(query.getCategory());
        List<TutoringEntity> filtered = entities().stream()
                .filter(entity -> districts.isEmpty()
                        || districts.contains(entity.getDistrict()))
                .filter(entity -> keyword == null || keywordMatches(entity, keyword))
                .filter(entity -> category == null || categoryMatches(entity, category))
                .toList();
        long total = filtered.size();
        int fromIndex = (int) Math.min((long) page * size, total);
        int toIndex = (int) Math.min((long) fromIndex + size, total);
        List<TutoringCardVO> items = filtered.subList(fromIndex, toIndex).stream()
                .map(this::toCard)
                .toList();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new TutoringPageVO(total, page, size, totalPages, items);
    }

    @Override
    public List<TutoringVO> batch(List<String> ids) {
        List<String> cleaned = validateBatchIds(ids);
        Map<String, TutoringEntity> byId = new LinkedHashMap<>();
        for (TutoringEntity entity : entities()) {
            byId.putIfAbsent(entity.getId(), entity);
        }
        List<TutoringVO> result = new ArrayList<>();
        for (String id : cleaned) {
            TutoringEntity entity = byId.get(id);
            if (entity != null) {
                result.add(toFullVo(entity));
            }
        }
        return result;
    }

    @Override
    public TutoringLegacyPageVO legacyPage(String district, String keyword, String category,
                                           int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), LEGACY_MAX_PAGE_SIZE);
        List<TutoringEntity> filtered = entities().stream()
                .filter(entity -> district == null || district.isBlank()
                        || district.equals(entity.getDistrict()))
                .filter(entity -> keyword == null || keyword.isBlank()
                        || keywordMatches(entity, keyword))
                .filter(entity -> category == null || category.isBlank()
                        || categoryMatches(entity, category))
                .toList();
        int fromIndex = Math.min(safePage * safeSize, filtered.size());
        int toIndex = Math.min(fromIndex + safeSize, filtered.size());
        List<TutoringVO> items = filtered.subList(fromIndex, toIndex).stream()
                .map(this::toFullVo)
                .toList();
        return new TutoringLegacyPageVO(filtered.size(), safePage, safeSize, items);
    }

    @Override
    public TutoringVO detail(String id) {
        return entities().stream()
                .filter(entity -> entity.getId() != null && entity.getId().equals(id))
                .findFirst()
                .map(this::toFullVo)
                .orElse(null);
    }

    private List<TutoringEntity> entities() {
        List<TutoringEntity> entities = tutoringSupplier.get();
        return entities == null ? List.of() : entities;
    }

    private TutoringCardVO toCard(TutoringEntity entity) {
        TutoringEnrichmentVO enrichment = enrichmentLookup.apply(entity.getId());
        return new TutoringCardVO(
                entity.getId(), entity.getNameZh(), entity.getNameEn(), entity.getDistrict(),
                entity.getAddressZh(), entity.getRegistrationNo(),
                entity.getCourseCategories(), entity.getSession(),
                enrichment != null, TutoringEnrichmentSummaryVO.from(enrichment));
    }

    private TutoringVO toFullVo(TutoringEntity entity) {
        TutoringVO vo = new TutoringVO();
        vo.setId(entity.getId());
        vo.setNameZh(entity.getNameZh());
        vo.setNameEn(entity.getNameEn());
        vo.setDistrict(entity.getDistrict());
        vo.setAddressZh(entity.getAddressZh());
        vo.setRegistrationNo(entity.getRegistrationNo());
        vo.setCourseCategories(entity.getCourseCategories());
        vo.setSession(entity.getSession());
        vo.setFeeRangeVotes(feedbackVotes.apply(entity.getId(), "fee:"));
        vo.setTagVotes(feedbackVotes.apply(entity.getId(), "tag:"));
        vo.setFeedbackCount(feedbackCount.apply(entity.getId()));
        vo.setEnrichment(enrichmentLookup.apply(entity.getId()));
        return vo;
    }

    private boolean keywordMatches(TutoringEntity entity, String keyword) {
        if (entity.getNameZh() != null && entity.getNameZh().contains(keyword)) {
            return true;
        }
        return entity.getNameEn() != null
                && entity.getNameEn().toLowerCase(Locale.ROOT)
                .contains(keyword.toLowerCase(Locale.ROOT));
    }

    private boolean categoryMatches(TutoringEntity entity, String category) {
        return entity.getCourseCategories() != null
                && entity.getCourseCategories().contains(category);
    }

    private Set<String> normalizeDistricts(List<String> districts) {
        if (districts == null || districts.isEmpty()) {
            return Set.of();
        }
        return districts.stream()
                .map(TutoringQueryServiceImpl::trimToNull)
                .filter(district -> district != null)
                .collect(Collectors.toSet());
    }

    private List<String> validateBatchIds(List<String> ids) {
        if (ids == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "ids 不可為空");
        }
        List<String> cleaned = ids.stream()
                .map(TutoringQueryServiceImpl::trimToNull)
                .filter(id -> id != null)
                .toList();
        if (cleaned.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "ids 不可為空");
        }
        if (cleaned.size() > MAX_BATCH_SIZE) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "ids 上限 " + MAX_BATCH_SIZE + " 個");
        }
        return cleaned;
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
