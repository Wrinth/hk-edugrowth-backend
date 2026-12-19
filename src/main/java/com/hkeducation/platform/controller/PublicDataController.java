package com.hkeducation.platform.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.job.store.EnrichmentStore;
import com.hkeducation.platform.job.store.PublicDataStore;
import com.hkeducation.platform.model.vo.SchoolVO;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 公共學校數據接口：REST 讀取 + 靜態 JSON 檔案導出雙通道。
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicDataController {

    /** 公共數據發布存儲。 */
    private final PublicDataStore publicDataStore;

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /** 深度補充數據儲存（雙層合併）。 */
    private final EnrichmentStore enrichmentStore;

    /**
     * 建立公共數據控制器。
     *
     * @param publicDataStore 公共數據發布存儲
     * @param objectMapper    JSON 處理器
     * @param enrichmentStore 深度補充數據儲存
     */
    public PublicDataController(PublicDataStore publicDataStore, ObjectMapper objectMapper,
                                EnrichmentStore enrichmentStore) {
        this.publicDataStore = publicDataStore;
        this.objectMapper = objectMapper;
        this.enrichmentStore = enrichmentStore;
    }

    private SchoolVO toVo(com.hkeducation.platform.model.entity.SchoolEntity entity) {
        SchoolVO vo = SchoolVO.fromEntity(entity);
        com.hkeducation.platform.model.vo.SchoolEnrichmentVO deep =
                enrichmentStore.schoolEnrichment(entity.getId());
        vo.setDeepData(deep != null);
        vo.setEnrichment(EnrichmentStore.mergeProfiles(entity.getOfficialProfile(), deep));
        return vo;
    }

    /**
     * 取得目前生效的學校公開數據。
     *
     * @return 統一響應體，數據為學校 VO 清單
     */
    @GetMapping("/schools")
    public ResponseEntity<Result<List<SchoolVO>>> listSchools() {
        List<SchoolVO> schools = publicDataStore.currentSchools().stream()
                .map(this::toVo)
                .toList();
        // 公共數據每日同步一次：容許瀏覽器/CDN 短暫快取＋背景更新，
        // 配合前端 IndexedDB stale-while-revalidate 減少冷啟動等待。
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(300, java.util.concurrent.TimeUnit.SECONDS)
                        .staleWhileRevalidate(86400, java.util.concurrent.TimeUnit.SECONDS)
                        .cachePublic())
                .body(Result.success(schools));
    }

    /**
     * 導出學校公開數據為 JSON 檔案下載。
     *
     * @return JSON 檔案響應
     * @throws JsonProcessingException 序列化失敗時拋出
     */
    @GetMapping("/schools/export")
    public ResponseEntity<byte[]> exportSchools() throws JsonProcessingException {
        List<SchoolVO> schools = publicDataStore.currentSchools().stream()
                .map(this::toVo)
                .toList();
        byte[] body = objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsBytes(schools);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"schools.json\"")
                .contentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
                .body(body);
    }
}
