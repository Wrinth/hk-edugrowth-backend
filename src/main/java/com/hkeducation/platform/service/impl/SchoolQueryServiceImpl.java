package com.hkeducation.platform.service.impl;

import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.job.store.PublicDataStore;
import com.hkeducation.platform.model.dto.SchoolQueryDTO;
import com.hkeducation.platform.model.entity.SchoolEntity;
import com.hkeducation.platform.model.vo.LandmarkVO;
import com.hkeducation.platform.model.vo.SchoolCardVO;
import com.hkeducation.platform.model.vo.SchoolCountVO;
import com.hkeducation.platform.model.vo.SchoolDetailStatsVO;
import com.hkeducation.platform.model.vo.SchoolEnrichmentSummaryVO;
import com.hkeducation.platform.model.vo.SchoolEnrichmentVO;
import com.hkeducation.platform.model.vo.SchoolMatchVO;
import com.hkeducation.platform.model.vo.SchoolMetaVO;
import com.hkeducation.platform.model.vo.SchoolPageVO;
import com.hkeducation.platform.model.vo.SchoolVO;
import com.hkeducation.platform.service.LandmarkCatalog;
import com.hkeducation.platform.service.SchoolQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 學校公開數據查詢服務實作（v2.9.0 後端分頁）。
 *
 * <p>篩選、排序、完整度、覆蓋與比較統計語義逐項對齊前端
 * filterSchools／tuitionForSession／budgetPass／netGroupRank／
 * completenessOf／coverageSplit／詳情面板統計／matchSchools，
 * 確保前後端切換期間結果一致。數據只讀記憶體快照與種子合併結果，
 * 不落庫、不記錄查詢內容。</p>
 *
 * @author hk-education-platform team
 */
@Service
public class SchoolQueryServiceImpl implements SchoolQueryService {

    /** 分頁每頁上限。 */
    private static final int MAX_PAGE_SIZE = 50;

    /** 批量查詢編號上限。 */
    private static final int MAX_BATCH_SIZE = 10;

    /** 配對每組回傳上限。 */
    private static final int MAX_LIMIT_PER_TIER = 20;

    /** 百分位／平均所需最小樣本數（與前端一致）。 */
    private static final int MIN_SAMPLE_SIZE = 10;

    /** 百分比換算基數。 */
    private static final int PERCENT_BASE = 100;

    /** Band 傾向最大值。 */
    private static final int MAX_BAND = 3;

    /** 班數文字最少分段數（與前端 parseClassCounts 一致）。 */
    private static final int MIN_CLASS_COUNT_PARTS = 2;

    /** 預設頁碼。 */
    private static final int DEFAULT_PAGE = 0;

    /** 預設每頁數量。 */
    private static final int DEFAULT_PAGE_SIZE = 20;

    /** 級別：學前班 N 班。 */
    private static final String LEVEL_PRE_NURSERY = "pre_nursery";

    /** 級別：幼稚園。 */
    private static final String LEVEL_KINDERGARTEN = "kindergarten";

    /** 級別：小學。 */
    private static final String LEVEL_PRIMARY = "primary";

    /** 級別：中學。 */
    private static final String LEVEL_SECONDARY = "secondary";

    /** 時段：半日班。 */
    private static final String SESSION_HALF_DAY = "half-day";

    /** 時段：全日班。 */
    private static final String SESSION_FULL_DAY = "full-day";

    /** 宗教篩選值：無宗教。 */
    private static final String RELIGION_NONE = "none";

    /** 完整度虛擬欄位：N 班學費（半日／全日／月費任一）。 */
    private static final String KEY_PRE_NURSERY_TUITION = "preNurseryTuition";

    /** 設 N 班的官方類別名稱。 */
    private static final String PRE_NURSERY_CATEGORY = "幼稚園暨幼兒中心";

    /** 合法級別編碼。 */
    private static final Set<String> LEVELS =
            Set.of(LEVEL_PRE_NURSERY, LEVEL_KINDERGARTEN, LEVEL_PRIMARY, LEVEL_SECONDARY);

    /** 合法時段編碼。 */
    private static final Set<String> SESSIONS = Set.of(SESSION_HALF_DAY, SESSION_FULL_DAY);

    /** 合法排序編碼。 */
    private static final Set<String> SORTS = Set.of("level", "tuition", "ratio", "name");

    /** 級別排序權重（按年齡由低至高，與前端 LEVEL_ORDER 一致）。 */
    private static final Map<String, Integer> LEVEL_ORDER = Map.of(
            LEVEL_PRE_NURSERY, 0, LEVEL_KINDERGARTEN, 1, LEVEL_PRIMARY, 2, LEVEL_SECONDARY, 3);

    /** 覆蓋統計欄位（與前端 coverageSplit 一致）。 */
    private static final List<String> COVERAGE_FIELDS = List.of(
            "admissionDeadline", "admissionQuota", "admissionRequirements", "openDayDate");

    /** Band 參考解析：band／組別加數字（與前端 parseBandRef 一致）。 */
    private static final Pattern BAND_WORD_PATTERN =
            Pattern.compile("(?:band|組別)\\s*([123])", Pattern.CASE_INSENSITIVE);

    /** Band 參考解析：數字加 abc 後綴。 */
    private static final Pattern BAND_SUFFIX_PATTERN =
            Pattern.compile("^\\s*([123])\\s*[abc]\\b", Pattern.CASE_INSENSITIVE);

    /** Band 參考解析：純數字。 */
    private static final Pattern BAND_ONLY_PATTERN =
            Pattern.compile("^\\s*([123])\\s*$");

    /** 統計文字分段分隔符（與前端 parseStats／parseClassCounts 一致）。 */
    private static final Pattern STAT_SPLIT_PATTERN = Pattern.compile("[、,，;；]");

    /** 統計百分比段格式（標籤加百分比）。 */
    private static final Pattern STAT_PART_PATTERN =
            Pattern.compile("^(.+?)\\s*(\\d+(?:\\.\\d+)?)\\s*%$");

    /** 班數段格式（標籤加班數）。 */
    private static final Pattern CLASS_COUNT_PART_PATTERN =
            Pattern.compile("^(.+?)\\s*(\\d+)\\s*班?$");

    /** 目前生效學校快照供應者。 */
    private final Supplier<List<SchoolEntity>> schoolsSupplier;

    /** 深度種子查詢（按學校編號）。 */
    private final Function<String, SchoolEnrichmentVO> deepLookup;

    /**
     * 建立查詢服務（Spring 注入）。
     *
     * @param publicDataStore 公共數據發布存儲
     * @param enrichmentStore 深度補充數據儲存
     */
    @Autowired
    public SchoolQueryServiceImpl(PublicDataStore publicDataStore,
                                  EnrichmentStore enrichmentStore) {
        this(publicDataStore::currentSchools, enrichmentStore::schoolEnrichment);
    }

    /**
     * 建立查詢服務（測試注入合成數據用）。
     *
     * @param schoolsSupplier 學校清單供應者
     * @param deepLookup 深度種子查詢
     */
    SchoolQueryServiceImpl(Supplier<List<SchoolEntity>> schoolsSupplier,
                           Function<String, SchoolEnrichmentVO> deepLookup) {
        this.schoolsSupplier = schoolsSupplier;
        this.deepLookup = deepLookup;
    }

    /** 學校查詢視圖：基礎實體加合併後補充數據與深度標記。 */
    private record SchoolView(SchoolEntity entity, SchoolEnrichmentVO enrichment,
                              boolean deepData) {
    }

    /** 正規化後篩選條件（已校驗、已去空白、地標已解析）。 */
    private record Filter(String keyword, String level, Set<String> districts,
                          String schoolNet, String netDistrict, boolean schemeOnly,
                          String session, Integer tuitionMax, boolean includeUnknownTuition,
                          String funding, String gender, String religion, String language,
                          boolean hasPreNursery, LandmarkVO landmark, String sort) {
    }

    @Override
    @Deprecated
    public List<SchoolVO> listAll() {
        return views().stream().map(this::toFullVo).toList();
    }

    @Override
    public SchoolPageVO page(SchoolQueryDTO query) {
        int page = validatePaging(query);
        Filter filter = normalize(query);
        List<SchoolView> all = views();
        List<SchoolView> filtered = filterViews(all, filter, null);
        filtered.sort(comparator(filter));
        long total = filtered.size();
        long excluded = excludedUnknownTuition(all, filter, total);
        int size = query.getSize() == null ? DEFAULT_PAGE_SIZE : query.getSize();
        int fromIndex = (int) Math.min((long) page * size, total);
        int toIndex = (int) Math.min((long) fromIndex + size, total);
        List<SchoolCardVO> items = filtered.subList(fromIndex, toIndex).stream()
                .map(this::toCard)
                .toList();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new SchoolPageVO(total, page, size, totalPages, excluded, items);
    }

    @Override
    public SchoolCountVO count(SchoolQueryDTO query) {
        Filter filter = normalize(query);
        List<SchoolView> all = views();
        long total = filterViews(all, filter, null).size();
        return new SchoolCountVO(total, excludedUnknownTuition(all, filter, total));
    }

    @Override
    public SchoolVO detail(String id) {
        List<SchoolView> all = views();
        for (SchoolView view : all) {
            if (view.entity().getId() != null && view.entity().getId().equals(id)) {
                SchoolVO vo = toFullVo(view);
                vo.setDetailStats(detailStats(view, all));
                return vo;
            }
        }
        return null;
    }

    @Override
    public List<SchoolVO> batch(List<String> ids) {
        List<String> cleaned = validateBatchIds(ids);
        Map<String, SchoolView> byId = new LinkedHashMap<>();
        for (SchoolView view : views()) {
            byId.putIfAbsent(view.entity().getId(), view);
        }
        List<SchoolVO> result = new ArrayList<>();
        for (String id : cleaned) {
            SchoolView view = byId.get(id);
            if (view != null) {
                result.add(toFullVo(view));
            }
        }
        return result;
    }

    @Override
    public SchoolMetaVO meta() {
        List<SchoolView> all = views();
        long deepCount = all.stream().filter(this::isDeep).count();
        long completeCount = all.stream()
                .filter(view -> completeness(view).complete())
                .count();
        Map<String, SchoolMetaVO.Coverage> coverage = new LinkedHashMap<>();
        for (String field : COVERAGE_FIELDS) {
            long generic = 0;
            long schoolBased = 0;
            for (SchoolView view : all) {
                String value = fieldValue(view.enrichment(), field);
                if (value == null || value.isEmpty()) {
                    continue;
                }
                if (isGenericField(view.enrichment(), field)) {
                    generic++;
                } else {
                    schoolBased++;
                }
            }
            coverage.put(field, new SchoolMetaVO.Coverage(generic, schoolBased, all.size()));
        }
        return new SchoolMetaVO(all.size(), deepCount, completeCount,
                countBy(all, view -> view.entity().getLevel()),
                countBy(all, view -> view.entity().getDistrict()),
                countBy(all, view -> view.entity().getSchoolNet()),
                coverage);
    }

    @Override
    public SchoolMatchVO match(List<String> districts, int band, int limitPerTier) {
        if (band < 1 || band > MAX_BAND) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "band 必須為 1 至 3");
        }
        if (limitPerTier < 1 || limitPerTier > MAX_LIMIT_PER_TIER) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "limitPerTier 必須為 1 至 " + MAX_LIMIT_PER_TIER);
        }
        Set<String> districtSet = normalizeDistricts(districts);
        Map<String, List<SchoolView>> tiers = new LinkedHashMap<>();
        tiers.put("reach", new ArrayList<>());
        tiers.put("match", new ArrayList<>());
        tiers.put("safe", new ArrayList<>());
        tiers.put("unknown", new ArrayList<>());
        for (SchoolView view : views()) {
            SchoolEntity entity = view.entity();
            if (!LEVEL_SECONDARY.equals(entity.getLevel())
                    || !districtSet.contains(entity.getDistrict())) {
                continue;
            }
            if (view.enrichment() != null && "closed".equals(view.enrichment().status())) {
                continue;
            }
            Integer schoolBand = parseBandRef(
                    view.enrichment() == null ? null : view.enrichment().bandReference());
            if (schoolBand == null) {
                tiers.get("unknown").add(view);
            } else if (schoolBand < band) {
                tiers.get("reach").add(view);
            } else if (schoolBand == band) {
                tiers.get("match").add(view);
            } else {
                tiers.get("safe").add(view);
            }
        }
        Collator collator = nameCollator();
        tiers.values().forEach(tier -> tier.sort(
                (a, b) -> compareName(a, b, collator)));
        return new SchoolMatchVO(
                tierCards(tiers.get("reach"), limitPerTier),
                tierCards(tiers.get("match"), limitPerTier),
                tierCards(tiers.get("safe"), limitPerTier),
                tierCards(tiers.get("unknown"), limitPerTier),
                new SchoolMatchVO.Counts(tiers.get("reach").size(), tiers.get("match").size(),
                        tiers.get("safe").size(), tiers.get("unknown").size()));
    }

    /**
     * 解析 Band 參考文字（與前端 parseBandRef 逐項一致）。
     *
     * @param reference Band 參考文字
     * @return Band 數字（1 至 3）；無法解析時為 null
     */
    static Integer parseBandRef(String reference) {
        if (reference == null || reference.isEmpty()) {
            return null;
        }
        Matcher matcher = BAND_WORD_PATTERN.matcher(reference);
        if (!matcher.find()) {
            matcher = BAND_SUFFIX_PATTERN.matcher(reference);
            if (!matcher.find()) {
                matcher = BAND_ONLY_PATTERN.matcher(reference);
                if (!matcher.find()) {
                    return null;
                }
            }
        }
        return Integer.valueOf(matcher.group(1));
    }

    private List<SchoolCardVO> tierCards(List<SchoolView> tier, int limitPerTier) {
        return tier.stream().limit(limitPerTier).map(this::toCard).toList();
    }

    private List<SchoolView> views() {
        List<SchoolEntity> schools = schoolsSupplier.get();
        if (schools == null) {
            return List.of();
        }
        return schools.stream().map(entity -> {
            SchoolEnrichmentVO deep = deepLookup.apply(entity.getId());
            SchoolEnrichmentVO merged =
                    EnrichmentStore.mergeProfiles(entity.getOfficialProfile(), deep);
            return new SchoolView(entity, merged, deep != null);
        }).toList();
    }

    private int validatePaging(SchoolQueryDTO query) {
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
        return page;
    }

    private Filter normalize(SchoolQueryDTO query) {
        if (query == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "查詢條件不可為空");
        }
        String level = trimToNull(query.getLevel());
        if (level != null && !LEVELS.contains(level)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "level 不合法");
        }
        String session = trimToNull(query.getSession());
        if (session != null && !SESSIONS.contains(session)) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "session 必須為 half-day 或 full-day");
        }
        String sort = trimToNull(query.getSort());
        if (sort == null) {
            sort = "level";
        } else if (!SORTS.contains(sort)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "sort 不合法");
        }
        if (query.getTuitionMax() != null && query.getTuitionMax() < 0) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "tuitionMax 不可小於 0");
        }
        LandmarkVO landmark = null;
        String landmarkName = trimToNull(query.getLandmark());
        if (landmarkName != null) {
            landmark = LandmarkCatalog.findByName(landmarkName).orElseThrow(() ->
                    new BusinessException(ResultCode.PARAM_INVALID, "landmark 不存在"));
        }
        return new Filter(trimToNull(query.getKeyword()), level,
                normalizeDistricts(query.getDistricts()),
                trimToNull(query.getSchoolNet()), trimToNull(query.getNetDistrict()),
                Boolean.TRUE.equals(query.getSchemeOnly()), session, query.getTuitionMax(),
                Boolean.TRUE.equals(query.getIncludeUnknownTuition()), trimToNull(query.getFunding()),
                trimToNull(query.getGender()), trimToNull(query.getReligion()),
                trimToNull(query.getLanguage()), Boolean.TRUE.equals(query.getHasPreNursery()), landmark, sort);
    }

    private Set<String> normalizeDistricts(List<String> districts) {
        if (districts == null || districts.isEmpty()) {
            return Set.of();
        }
        return districts.stream()
                .map(SchoolQueryServiceImpl::trimToNull)
                .filter(district -> district != null)
                .collect(Collectors.toSet());
    }

    private List<String> validateBatchIds(List<String> ids) {
        if (ids == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "ids 不可為空");
        }
        List<String> cleaned = ids.stream()
                .map(SchoolQueryServiceImpl::trimToNull)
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

    private long excludedUnknownTuition(List<SchoolView> all, Filter filter, long total) {
        if (filter.tuitionMax() == null || filter.includeUnknownTuition()) {
            return 0;
        }
        return filterViews(all, filter, Boolean.TRUE).size() - total;
    }

    private List<SchoolView> filterViews(List<SchoolView> all, Filter filter,
                                         Boolean includeUnknownOverride) {
        boolean includeUnknown = includeUnknownOverride != null
                ? includeUnknownOverride : filter.includeUnknownTuition();
        List<SchoolView> result = new ArrayList<>();
        for (SchoolView view : all) {
            if (matches(view, filter, includeUnknown)) {
                result.add(view);
            }
        }
        return result;
    }

    private boolean matches(SchoolView view, Filter filter, boolean includeUnknown) {
        SchoolEntity entity = view.entity();
        if (filter.level() != null && !levelMatches(entity, filter.level())) {
            return false;
        }
        if (!filter.districts().isEmpty()
                && !filter.districts().contains(entity.getDistrict())) {
            return false;
        }
        if (!landmarkMatches(entity, filter.landmark())) {
            return false;
        }
        if (filter.keyword() != null && !keywordMatches(entity, filter.keyword())) {
            return false;
        }
        if (filter.schemeOnly() && !schemeMatches(entity)) {
            return false;
        }
        if (filter.session() != null && !sessionMatches(entity, filter.session())
                && !includeUnknown) {
            return false;
        }
        if (!budgetMatches(entity, filter, includeUnknown)) {
            return false;
        }
        if (filter.hasPreNursery() && !hasPreNursery(entity)) {
            return false;
        }
        if (filter.funding() != null && !filter.funding().equals(entity.getFundingType())) {
            return false;
        }
        if (filter.gender() != null && !filter.gender().equals(entity.getGender())) {
            return false;
        }
        if (filter.religion() != null && !religionMatches(entity, filter.religion())) {
            return false;
        }
        if (filter.schoolNet() != null && !netMatches(entity, filter)) {
            return false;
        }
        return filter.language() == null
                || languageText(view.enrichment()).contains(filter.language());
    }

    private boolean levelMatches(SchoolEntity entity, String level) {
        return level.equals(entity.getLevel())
                || (LEVEL_PRE_NURSERY.equals(level)
                && PRE_NURSERY_CATEGORY.equals(entity.getCategory()));
    }

    private boolean landmarkMatches(SchoolEntity entity, LandmarkVO landmark) {
        if (landmark == null || landmark.schoolNet() == null) {
            return true;
        }
        if (String.valueOf(landmark.schoolNet()).equals(entity.getSchoolNet())) {
            return true;
        }
        return landmark.district().equals(entity.getDistrict())
                && isBlank(entity.getSchoolNet());
    }

    private boolean keywordMatches(SchoolEntity entity, String keyword) {
        if (entity.getNameZh() != null && entity.getNameZh().contains(keyword)) {
            return true;
        }
        return entity.getNameEn() != null
                && entity.getNameEn().toLowerCase(Locale.ROOT)
                .contains(keyword.toLowerCase(Locale.ROOT));
    }

    private boolean schemeMatches(SchoolEntity entity) {
        return isEarlyChildhood(entity)
                && Boolean.TRUE.equals(entity.getJoinsKindergartenEducationScheme());
    }

    private boolean sessionMatches(SchoolEntity entity, String session) {
        if (!isEarlyChildhood(entity)) {
            return false;
        }
        return SESSION_HALF_DAY.equals(session)
                ? entity.getTuitionHalfDayHkd() != null
                : entity.getTuitionFullDayHkd() != null;
    }

    private boolean budgetMatches(SchoolEntity entity, Filter filter,
                                  boolean includeUnknown) {
        if (filter.tuitionMax() == null) {
            return true;
        }
        Integer fee = tuitionForSession(entity, filter.session());
        if (fee == null) {
            return includeUnknown;
        }
        return fee <= filter.tuitionMax();
    }

    private boolean religionMatches(SchoolEntity entity, String religion) {
        if (RELIGION_NONE.equals(religion)) {
            return isBlank(entity.getReligion());
        }
        return religion.equals(entity.getReligion());
    }

    private boolean netMatches(SchoolEntity entity, Filter filter) {
        if (filter.schoolNet().equals(entity.getSchoolNet())) {
            return true;
        }
        return isBlank(entity.getSchoolNet())
                && LEVEL_PRIMARY.equals(entity.getLevel())
                && filter.netDistrict() != null
                && filter.netDistrict().equals(entity.getDistrict());
    }

    private String languageText(SchoolEnrichmentVO enrichment) {
        if (enrichment == null) {
            return "  ";
        }
        return nullToEmpty(enrichment.mediumOfInstruction()) + " "
                + nullToEmpty(enrichment.teachingLanguage()) + " ";
    }

    private Comparator<SchoolView> comparator(Filter filter) {
        Collator collator = nameCollator();
        Comparator<SchoolView> bySort = switch (filter.sort()) {
            case "tuition" -> (a, b) -> compareNullable(
                    tuitionForSession(a.entity(), null),
                    tuitionForSession(b.entity(), null));
            case "ratio" -> (a, b) -> compareNullable(
                    a.entity().getStudentTeacherRatio(),
                    b.entity().getStudentTeacherRatio());
            case "name" -> (a, b) -> compareName(a, b, collator);
            default -> (a, b) -> {
                int byLevel = Integer.compare(levelOrder(a.entity()), levelOrder(b.entity()));
                return byLevel != 0 ? byLevel : compareName(a, b, collator);
            };
        };
        if (filter.schoolNet() == null) {
            return bySort;
        }
        String net = filter.schoolNet();
        return Comparator.comparingInt((SchoolView view) -> netGroupRank(view.entity(), net))
                .thenComparing(bySort);
    }

    private int netGroupRank(SchoolEntity entity, String net) {
        if (isSpecialSchool(entity)) {
            return 3;
        }
        if (net != null && net.equals(entity.getSchoolNet())) {
            return "government".equals(entity.getFundingType())
                    || "aided".equals(entity.getFundingType()) ? 0 : 1;
        }
        return 2;
    }

    private boolean isSpecialSchool(SchoolEntity entity) {
        String category = nullToEmpty(entity.getCategory());
        String nameZh = nullToEmpty(entity.getNameZh());
        return category.contains("特殊學校") || category.contains("特殊教育")
                || nameZh.contains("特殊學校");
    }

    private SchoolCardVO toCard(SchoolView view) {
        SchoolEntity entity = view.entity();
        return new SchoolCardVO(
                entity.getId(), entity.getNameZh(), entity.getNameEn(), entity.getLevel(),
                entity.getDistrict(), entity.getSchoolNet(), entity.getFundingType(),
                entity.getAnnualTuitionHkd(), entity.getTuitionHalfDayHkd(),
                entity.getTuitionFullDayHkd(), entity.getStudentTeacherRatio(),
                entity.getAddressZh(), entity.getWebsite(), entity.getCategory(),
                entity.getGender(), entity.getReligion(), entity.getSession(),
                entity.getJoinsKindergartenEducationScheme(), entity.getUpdatedAt(),
                entity.getSourceUrl(), view.deepData(), completeness(view),
                SchoolEnrichmentSummaryVO.from(view.enrichment()));
    }

    private SchoolVO toFullVo(SchoolView view) {
        SchoolVO vo = SchoolVO.fromEntity(view.entity());
        vo.setDeepData(view.deepData());
        vo.setEnrichment(view.enrichment());
        return vo;
    }

    private SchoolCardVO.Completeness completeness(SchoolView view) {
        SchoolEnrichmentVO enrichment = view.enrichment();
        List<String> keys = new ArrayList<>(List.of("phone", "email", "admissionDeadline",
                "admissionQuota", "admissionRequirements", "openDayDate", "tuitionYear"));
        if (LEVEL_PRIMARY.equals(view.entity().getLevel())) {
            keys.add("throughTrainInfo");
        }
        if (hasPreNursery(view.entity())) {
            keys.add("preNurseryAge");
            keys.add("preNurseryQuota");
            keys.add(KEY_PRE_NURSERY_TUITION);
        }
        int done = 0;
        int generic = 0;
        for (String key : keys) {
            if (!completenessPresent(enrichment, key)) {
                continue;
            }
            done++;
            if (isGenericField(enrichment, key)) {
                generic++;
            }
        }
        return new SchoolCardVO.Completeness(done, keys.size(), generic, done - generic,
                done == keys.size());
    }

    private boolean completenessPresent(SchoolEnrichmentVO enrichment, String key) {
        if (enrichment == null) {
            return false;
        }
        if (KEY_PRE_NURSERY_TUITION.equals(key)) {
            return isTruthyAmount(enrichment.preNurseryTuitionHalfDay())
                    || isTruthyAmount(enrichment.preNurseryTuitionFullDay())
                    || (enrichment.preNurseryTuitionMonthly() != null
                    && !enrichment.preNurseryTuitionMonthly().isEmpty());
        }
        String value = fieldValue(enrichment, key);
        return value != null && !value.isEmpty();
    }

    private boolean isDeep(SchoolView view) {
        return view.deepData()
                || (view.enrichment() != null
                && view.enrichment().minedAt() != null
                && !view.enrichment().minedAt().isEmpty());
    }

    private Map<String, Long> countBy(List<SchoolView> all,
                                      Function<SchoolView, String> extractor) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (SchoolView view : all) {
            String key = extractor.apply(view);
            if (key == null || key.isBlank()) {
                continue;
            }
            counts.merge(key, 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
    }

    private SchoolDetailStatsVO detailStats(SchoolView mine, List<SchoolView> all) {
        Integer myTuition = tuitionForSession(mine.entity(), null);
        List<Integer> tuitionPeers = new ArrayList<>();
        List<Integer> teacherCounts = new ArrayList<>();
        List<Integer> classTotals = new ArrayList<>();
        for (SchoolView view : all) {
            if (!nullToEmpty(mine.entity().getLevel())
                    .equals(nullToEmpty(view.entity().getLevel()))) {
                continue;
            }
            Integer tuition = tuitionForSession(view.entity(), null);
            if (tuition != null && tuition > 0) {
                tuitionPeers.add(tuition);
            }
            if (view.enrichment() != null
                    && view.enrichment().teacherCountNum() != null) {
                teacherCounts.add(view.enrichment().teacherCountNum());
            }
            Integer classTotal = view.enrichment() == null ? null
                    : parseClassCountsTotal(view.enrichment().classCounts());
            if (classTotal != null) {
                classTotals.add(classTotal);
            }
        }
        Integer tuitionPercentile = null;
        if (myTuition != null && myTuition > 0 && tuitionPeers.size() >= MIN_SAMPLE_SIZE) {
            long notAbove = tuitionPeers.stream().filter(value -> value <= myTuition).count();
            tuitionPercentile = (int) Math.round(
                    (double) notAbove / tuitionPeers.size() * PERCENT_BASE);
        }
        SchoolEnrichmentVO enrichment = mine.enrichment();
        return new SchoolDetailStatsVO(
                tuitionPercentile,
                tuitionPeers.size(),
                statAverages(all, enrichment == null ? null
                        : enrichment.teacherQualificationStats(),
                        SchoolEnrichmentVO::teacherQualificationStats),
                statAverages(all, enrichment == null ? null
                        : enrichment.teacherExperienceStats(),
                        SchoolEnrichmentVO::teacherExperienceStats),
                percentileOf(enrichment == null ? null : enrichment.teacherCountNum(),
                        teacherCounts),
                teacherCounts.size(),
                percentileOf(enrichment == null ? null
                        : parseClassCountsTotal(enrichment.classCounts()), classTotals),
                classTotals.size());
    }

    private Map<String, SchoolDetailStatsVO.StatAverage> statAverages(
            List<SchoolView> all, String myStats,
            Function<SchoolEnrichmentVO, String> extractor) {
        Map<String, Double> mine = parseStats(myStats);
        if (mine == null) {
            return Map.of();
        }
        Map<String, List<Double>> valuesByLabel = new LinkedHashMap<>();
        for (SchoolView view : all) {
            if (view.enrichment() == null) {
                continue;
            }
            Map<String, Double> rows = parseStats(extractor.apply(view.enrichment()));
            if (rows == null) {
                continue;
            }
            rows.forEach((label, pct) -> valuesByLabel
                    .computeIfAbsent(label, key -> new ArrayList<>()).add(pct));
        }
        Map<String, SchoolDetailStatsVO.StatAverage> result = new LinkedHashMap<>();
        for (String label : mine.keySet()) {
            List<Double> values = valuesByLabel.getOrDefault(label, List.of());
            if (values.size() < MIN_SAMPLE_SIZE) {
                continue;
            }
            double average = values.stream().mapToDouble(Double::doubleValue).average()
                    .orElse(0);
            result.put(label, new SchoolDetailStatsVO.StatAverage(
                    (int) Math.round(average), values.size()));
        }
        return result;
    }

    private Integer percentileOf(Integer value, List<Integer> values) {
        if (value == null || values.size() < MIN_SAMPLE_SIZE) {
            return null;
        }
        long below = values.stream().filter(candidate -> candidate < value).count();
        return (int) Math.round((double) below / values.size() * PERCENT_BASE);
    }

    private Map<String, Double> parseStats(String stats) {
        if (stats == null || stats.isEmpty()) {
            return null;
        }
        Map<String, Double> rows = new LinkedHashMap<>();
        for (String part : STAT_SPLIT_PATTERN.split(stats)) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Matcher matcher = STAT_PART_PATTERN.matcher(trimmed);
            if (!matcher.matches() || matcher.group(1).trim().isEmpty()) {
                return null;
            }
            double pct = Math.min(PERCENT_BASE, Double.parseDouble(matcher.group(2)));
            rows.put(matcher.group(1).trim(), pct);
        }
        return rows.isEmpty() ? null : rows;
    }

    private Integer parseClassCountsTotal(String classCounts) {
        if (classCounts == null || classCounts.isEmpty()) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (String part : STAT_SPLIT_PATTERN.split(classCounts)) {
            if (!part.trim().isEmpty()) {
                parts.add(part.trim());
            }
        }
        if (parts.size() < MIN_CLASS_COUNT_PARTS) {
            return null;
        }
        int total = 0;
        for (String part : parts) {
            Matcher matcher = CLASS_COUNT_PART_PATTERN.matcher(part);
            if (!matcher.matches() || matcher.group(1).trim().isEmpty()) {
                return null;
            }
            total += Integer.parseInt(matcher.group(2));
        }
        return total;
    }

    private Integer tuitionForSession(SchoolEntity entity, String session) {
        if (isFreeSchool(entity)) {
            return 0;
        }
        if (isEarlyChildhood(entity)) {
            if (SESSION_HALF_DAY.equals(session)) {
                return entity.getTuitionHalfDayHkd();
            }
            if (SESSION_FULL_DAY.equals(session)) {
                return entity.getTuitionFullDayHkd();
            }
            Integer half = entity.getTuitionHalfDayHkd();
            Integer full = entity.getTuitionFullDayHkd();
            if (half == null) {
                return full;
            }
            if (full == null) {
                return half;
            }
            return Math.min(half, full);
        }
        return entity.getAnnualTuitionHkd();
    }

    private boolean isFreeSchool(SchoolEntity entity) {
        return (LEVEL_PRIMARY.equals(entity.getLevel()) || LEVEL_SECONDARY.equals(entity.getLevel()))
                && ("government".equals(entity.getFundingType())
                || "aided".equals(entity.getFundingType()));
    }

    private boolean isEarlyChildhood(SchoolEntity entity) {
        return LEVEL_KINDERGARTEN.equals(entity.getLevel())
                || LEVEL_PRE_NURSERY.equals(entity.getLevel());
    }

    private boolean hasPreNursery(SchoolEntity entity) {
        return LEVEL_PRE_NURSERY.equals(entity.getLevel())
                || PRE_NURSERY_CATEGORY.equals(entity.getCategory());
    }

    private boolean isGenericField(SchoolEnrichmentVO enrichment, String field) {
        return enrichment != null && enrichment.genericFields() != null
                && enrichment.genericFields().contains(field);
    }

    private String fieldValue(SchoolEnrichmentVO enrichment, String field) {
        if (enrichment == null) {
            return null;
        }
        return switch (field) {
            case "phone" -> enrichment.phone();
            case "email" -> enrichment.email();
            case "admissionDeadline" -> enrichment.admissionDeadline();
            case "admissionQuota" -> enrichment.admissionQuota();
            case "admissionRequirements" -> enrichment.admissionRequirements();
            case "openDayDate" -> enrichment.openDayDate();
            case "tuitionYear" -> enrichment.tuitionYear();
            case "throughTrainInfo" -> enrichment.throughTrainInfo();
            case "preNurseryAge" -> enrichment.preNurseryAge();
            case "preNurseryQuota" -> enrichment.preNurseryQuota();
            default -> null;
        };
    }

    private int levelOrder(SchoolEntity entity) {
        return LEVEL_ORDER.getOrDefault(entity.getLevel(), Integer.MAX_VALUE);
    }

    private Collator nameCollator() {
        return Collator.getInstance(Locale.forLanguageTag("zh-HK"));
    }

    private int compareName(SchoolView a, SchoolView b, Collator collator) {
        return collator.compare(nullToEmpty(a.entity().getNameZh()),
                nullToEmpty(b.entity().getNameZh()));
    }

    private <T extends Comparable<T>> int compareNullable(T a, T b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }
        return a.compareTo(b);
    }

    private boolean isTruthyAmount(Integer amount) {
        return amount != null && amount != 0;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
