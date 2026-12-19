package com.hkeducation.platform.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.model.dto.SchoolQueryDTO;
import com.hkeducation.platform.model.vo.SchoolCountVO;
import com.hkeducation.platform.model.vo.SchoolMatchVO;
import com.hkeducation.platform.model.vo.SchoolMetaVO;
import com.hkeducation.platform.model.vo.SchoolPageVO;
import com.hkeducation.platform.model.vo.SchoolVO;
import com.hkeducation.platform.service.SchoolQueryService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 公共學校數據接口：v2.9.0 後端分頁查詢加舊版全量兼容。
 *
 * <p>Controller 只負責收參與組裝響應，篩選邏輯在 Service 層；
 * 具體路徑（page／meta／batch／match／count）優先於 /{id}。
 * 公共數據每日同步一次，新接口容許短暫快取加背景更新。</p>
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicDataController {

    /** 學校查詢服務。 */
    private final SchoolQueryService schoolQueryService;

    /** JSON 處理器（檔案導出用）。 */
    private final ObjectMapper objectMapper;

    /**
     * 建立公共數據控制器。
     *
     * @param schoolQueryService 學校查詢服務
     * @param objectMapper JSON 處理器
     */
    public PublicDataController(SchoolQueryService schoolQueryService,
                                ObjectMapper objectMapper) {
        this.schoolQueryService = schoolQueryService;
        this.objectMapper = objectMapper;
    }

    /**
     * 取得目前生效的學校公開數據（全量，舊版兼容）。
     *
     * @return 統一響應體，數據為學校 VO 清單
     * @deprecated 全量回應過大，新前端改用 GET /schools/page 分頁接口
     */
    @Deprecated
    @GetMapping("/schools")
    public ResponseEntity<Result<List<SchoolVO>>> listSchools() {
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.listAll()));
    }

    /**
     * 導出學校公開數據為 JSON 檔案下載。
     *
     * @return JSON 檔案響應
     * @throws JsonProcessingException 序列化失敗時拋出
     */
    @GetMapping("/schools/export")
    public ResponseEntity<byte[]> exportSchools() throws JsonProcessingException {
        byte[] body = objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsBytes(schoolQueryService.listAll());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"schools.json\"")
                .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                .body(body);
    }

    /**
     * 分頁查詢學校卡片（篩選語義與前端 filterSchools 對齊）。
     *
     * @param page 頁碼（由 0 開始）
     * @param size 每頁數量（上限 50）
     * @param keyword 校名關鍵字
     * @param level 級別
     * @param districts 地區多選（逗號分隔）
     * @param schoolNet 小一校網編號
     * @param netDistrict 校網所屬地區
     * @param schemeOnly 只看券校
     * @param session 時段（half-day／full-day）
     * @param tuitionMax 全年學費上限（港元）
     * @param includeUnknownTuition 包含學費待核實
     * @param funding 資助種類編碼
     * @param gender 學生性別
     * @param religion 宗教背景（none 為無宗教）
     * @param language 教學語言關鍵字
     * @param hasPreNursery 只看設 N 班
     * @param landmark 地標名稱
     * @param sort 排序（level／tuition／ratio／name）
     * @return 分頁結果
     */
    @GetMapping("/schools/page")
    public ResponseEntity<Result<SchoolPageVO>> pageSchools(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String districts,
            @RequestParam(required = false) String schoolNet,
            @RequestParam(required = false) String netDistrict,
            @RequestParam(defaultValue = "false") boolean schemeOnly,
            @RequestParam(required = false) String session,
            @RequestParam(required = false) Integer tuitionMax,
            @RequestParam(defaultValue = "false") boolean includeUnknownTuition,
            @RequestParam(required = false) String funding,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String religion,
            @RequestParam(required = false) String language,
            @RequestParam(defaultValue = "false") boolean hasPreNursery,
            @RequestParam(required = false) String landmark,
            @RequestParam(defaultValue = "level") String sort) {
        SchoolQueryDTO query = buildQuery(keyword, level, districts, schoolNet, netDistrict,
                schemeOnly, session, tuitionMax, includeUnknownTuition, funding, gender,
                religion, language, hasPreNursery, landmark);
        query.setPage(page);
        query.setSize(size);
        query.setSort(sort);
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.page(query)));
    }

    /**
     * 按分頁接口同一套篩選參數計數。
     *
     * @param keyword 校名關鍵字
     * @param level 級別
     * @param districts 地區多選（逗號分隔）
     * @param schoolNet 小一校網編號
     * @param netDistrict 校網所屬地區
     * @param schemeOnly 只看券校
     * @param session 時段（half-day／full-day）
     * @param tuitionMax 全年學費上限（港元）
     * @param includeUnknownTuition 包含學費待核實
     * @param funding 資助種類編碼
     * @param gender 學生性別
     * @param religion 宗教背景（none 為無宗教）
     * @param language 教學語言關鍵字
     * @param hasPreNursery 只看設 N 班
     * @param landmark 地標名稱
     * @return 總數與學費待核實未計入數
     */
    @GetMapping("/schools/count")
    public ResponseEntity<Result<SchoolCountVO>> countSchools(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String districts,
            @RequestParam(required = false) String schoolNet,
            @RequestParam(required = false) String netDistrict,
            @RequestParam(defaultValue = "false") boolean schemeOnly,
            @RequestParam(required = false) String session,
            @RequestParam(required = false) Integer tuitionMax,
            @RequestParam(defaultValue = "false") boolean includeUnknownTuition,
            @RequestParam(required = false) String funding,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String religion,
            @RequestParam(required = false) String language,
            @RequestParam(defaultValue = "false") boolean hasPreNursery,
            @RequestParam(required = false) String landmark) {
        SchoolQueryDTO query = buildQuery(keyword, level, districts, schoolNet, netDistrict,
                schemeOnly, session, tuitionMax, includeUnknownTuition, funding, gender,
                religion, language, hasPreNursery, landmark);
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.count(query)));
    }

    /**
     * 取得學校數據總覽（覆蓋說明與篩選計數）。
     *
     * @return 總覽結果
     */
    @GetMapping("/schools/meta")
    public ResponseEntity<Result<SchoolMetaVO>> schoolMeta() {
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.meta()));
    }

    /**
     * 按編號批量查詢學校全字段（上限 10，保持輸入順序）。
     *
     * @param ids 學校編號（逗號分隔）
     * @return 學校 VO 清單（不存在者跳過）
     */
    @GetMapping("/schools/batch")
    public ResponseEntity<Result<List<SchoolVO>>> batchSchools(
            @RequestParam String ids) {
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.batch(splitCsv(ids))));
    }

    /**
     * 升中 Band 配對（進取／匹配／穩陣／整理中）。
     *
     * @param districts 心儀地區（逗號分隔）
     * @param band 孩子 Band 傾向（1 至 3）
     * @param limitPerTier 每組回傳上限（預設 6，上限 20）
     * @return 配對結果
     */
    @GetMapping("/schools/match")
    public ResponseEntity<Result<SchoolMatchVO>> matchSchools(
            @RequestParam(required = false) String districts,
            @RequestParam int band,
            @RequestParam(defaultValue = "6") int limitPerTier) {
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.match(
                        splitCsv(districts), band, limitPerTier)));
    }

    /**
     * 按編號查詢單間學校全字段及比較統計（分享直達詳情用）。
     *
     * @param id 學校編號
     * @return 學校資料；不存在時 data 為 null
     */
    @GetMapping("/schools/{id}")
    public ResponseEntity<Result<SchoolVO>> getSchool(@PathVariable String id) {
        return ResponseEntity.ok()
                .cacheControl(publicCacheControl())
                .body(Result.success(schoolQueryService.detail(id)));
    }

    private SchoolQueryDTO buildQuery(String keyword, String level, String districts,
                                      String schoolNet, String netDistrict, boolean schemeOnly,
                                      String session, Integer tuitionMax,
                                      boolean includeUnknownTuition, String funding,
                                      String gender, String religion, String language,
                                      boolean hasPreNursery, String landmark) {
        SchoolQueryDTO query = new SchoolQueryDTO();
        query.setKeyword(keyword);
        query.setLevel(level);
        query.setDistricts(splitCsv(districts));
        query.setSchoolNet(schoolNet);
        query.setNetDistrict(netDistrict);
        query.setSchemeOnly(schemeOnly);
        query.setSession(session);
        query.setTuitionMax(tuitionMax);
        query.setIncludeUnknownTuition(includeUnknownTuition);
        query.setFunding(funding);
        query.setGender(gender);
        query.setReligion(religion);
        query.setLanguage(language);
        query.setHasPreNursery(hasPreNursery);
        query.setLandmark(landmark);
        return query;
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
