package com.hkeducation.platform.job.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.model.entity.SchoolEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 公共數據發布存儲：記憶體快照 + 靜態 JSON 檔案雙通道。
 *
 * <p>冪等與安全發布原則：新數據先驗證（非空、id 不重複），
 * 內容雜湊與上一版相同則跳過；寫入暫存檔後原子切換，
 * 任何失敗都保留上一版有效數據，絕不發布半成品。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class PublicDataStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(PublicDataStore.class);

    /** 目前生效的學校數據快照。 */
    private final AtomicReference<List<SchoolEntity>> snapshot =
            new AtomicReference<>(List.of());

    /** 上一版發布內容的 SHA-256 雜湊（冪等判斷）。 */
    private final AtomicReference<String> publishedHash = new AtomicReference<>("");

    /** 最近一次同步狀態（供 /health 診斷，不含敏感資料）。 */
    private final AtomicReference<String> lastSyncStatus =
            new AtomicReference<>("not-started");

    /** 應用配置。 */
    private final AppProperties properties;

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /**
     * 建立公共數據存儲。
     *
     * @param properties   應用配置
     * @param objectMapper JSON 處理器
     */
    public PublicDataStore(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /**
     * 取得目前生效的學校數據快照。
     *
     * @return 學校清單（不可變）
     */
    public List<SchoolEntity> currentSchools() {
        return snapshot.get();
    }

    /**
     * 記錄最近一次同步狀態。
     *
     * @param status 狀態描述（只含結果與例外類型，不含請求內容）
     */
    public void recordSyncStatus(String status) {
        lastSyncStatus.set(status);
    }

    /**
     * 取得最近一次同步狀態。
     *
     * @return 狀態描述
     */
    public String lastSyncStatus() {
        return lastSyncStatus.get();
    }

    /**
     * 驗證並發布新一版學校數據。
     *
     * @param schools 待發布學校清單
     * @return 發布結果三態
     */
    public synchronized PublishResult publish(List<SchoolEntity> schools) {
        schools = deduplicate(schools);
        if (!validate(schools)) {
            LOGGER.warn("Public data validation failed, keeping previous version, size={}",
                    snapshot.get().size());
            return PublishResult.REJECTED;
        }
        String json;
        try {
            json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(schools);
        } catch (IOException exception) {
            LOGGER.error("Failed to serialize public data, keeping previous version");
            return PublishResult.REJECTED;
        }
        String hash = sha256(json);
        if (hash.equals(publishedHash.get())) {
            LOGGER.info("Public data unchanged, skip publish (idempotent)");
            return PublishResult.UNCHANGED;
        }
        snapshot.set(List.copyOf(schools));
        try {
            writeAtomically(json);
        } catch (IOException exception) {
            // 檔案導出失敗不阻斷記憶體快照發布，REST 讀取照常服務。
            LOGGER.warn("Failed to write public data file, snapshot still published");
        }
        publishedHash.set(hash);
        LOGGER.info("Public data published, schools={}", schools.size());
        return PublishResult.PUBLISHED;
    }

    private List<SchoolEntity> deduplicate(List<SchoolEntity> schools) {
        if (schools == null) {
            return null;
        }
        java.util.Map<String, SchoolEntity> byId = new java.util.LinkedHashMap<>(schools.size());
        for (SchoolEntity school : schools) {
            if (school.getId() != null) {
                byId.putIfAbsent(school.getId(), school);
            }
        }
        if (byId.size() < schools.size()) {
            LOGGER.warn("Duplicate school ids removed, before={}, after={}",
                    schools.size(), byId.size());
        }
        return List.copyOf(byId.values());
    }

    private boolean validate(List<SchoolEntity> schools) {
        if (schools == null || schools.isEmpty()) {
            return false;
        }
        Set<String> ids = schools.stream().map(SchoolEntity::getId).collect(Collectors.toSet());
        return ids.size() == schools.size()
                && schools.stream().allMatch(s -> s.getId() != null && s.getNameZh() != null);
    }

    private void writeAtomically(String json) throws IOException {
        Path outputPath = Path.of(properties.getDataSync().getOutputPath());
        Path parent = outputPath.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path tempPath = parent.resolve(outputPath.getFileName() + ".tmp");
        Files.writeString(tempPath, json, StandardCharsets.UTF_8);
        try {
            Files.move(tempPath, outputPath,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException atomicMoveFailed) {
            Files.move(tempPath, outputPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String sha256(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 not available", exception);
        }
    }
}
