package com.hkeducation.platform.job.store;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.model.entity.TutoringEntity;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 持牌補習社發布存儲與匿名回報計數器。
 *
 * <p>名單發布遵循 SHA-256 冪等與失敗保留舊版；回報只累加結構化計數器
 * 並持久化至 JSON，絕不儲存任何用戶個資或自由文字。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class TutoringStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(TutoringStore.class);

    /** 目前生效的名單快照。 */
    private final AtomicReference<List<TutoringEntity>> snapshot =
            new AtomicReference<>(List.of());

    /** 上一版發布內容雜湊（冪等判斷）。 */
    private final AtomicReference<String> publishedHash = new AtomicReference<>("");

    /** 最近一次同步狀態（供診斷）。 */
    private final AtomicReference<String> lastSyncStatus =
            new AtomicReference<>("not-started");

    /** 回報計數器：補習社 id 到（計數鍵到票數）。 */
    private final Map<String, Map<String, AtomicLong>> feedbackCounters =
            new ConcurrentHashMap<>(256);

    /** 應用配置。 */
    private final AppProperties properties;

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /**
     * 建立存儲並載入既有回報計數器。
     *
     * @param properties   應用配置
     * @param objectMapper JSON 處理器
     */
    public TutoringStore(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        loadFeedbackCounters();
    }

    /** @return 目前名單快照 */
    public List<TutoringEntity> currentTutoring() {
        return snapshot.get();
    }

    /** @return 最近一次同步狀態 */
    public String lastSyncStatus() {
        return lastSyncStatus.get();
    }

    /** @param status 同步狀態 */
    public void recordSyncStatus(String status) {
        lastSyncStatus.set(status);
    }

    /**
     * 驗證並發布新一版名單（冪等、失敗保留舊版）。
     *
     * @param tutoring 待發布名單
     * @return 發布結果三態
     */
    public synchronized PublishResult publish(List<TutoringEntity> tutoring) {
        if (tutoring == null || tutoring.isEmpty()) {
            LOGGER.warn("Tutoring publish rejected, empty list");
            return PublishResult.REJECTED;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(tutoring);
        } catch (IOException exception) {
            LOGGER.error("Failed to serialize tutoring data, keeping previous version");
            return PublishResult.REJECTED;
        }
        String hash = sha256(json);
        if (hash.equals(publishedHash.get())) {
            LOGGER.info("Tutoring data unchanged, skip publish (idempotent)");
            return PublishResult.UNCHANGED;
        }
        snapshot.set(List.copyOf(tutoring));
        publishedHash.set(hash);
        LOGGER.info("Tutoring data published, count={}", tutoring.size());
        return PublishResult.PUBLISHED;
    }

    /**
     * 累加一次匿名回報並持久化計數器。
     *
     * @param tutoringId 補習社 id
     * @param feeRange   學費區間編碼
     * @param tags       教學標籤編碼列表
     */
    public void recordFeedback(String tutoringId, String feeRange, List<String> tags) {
        Map<String, AtomicLong> counters = feedbackCounters
                .computeIfAbsent(tutoringId, key -> new ConcurrentHashMap<>(16));
        counters.computeIfAbsent("fee:" + feeRange, key -> new AtomicLong()).incrementAndGet();
        if (tags != null) {
            for (String tag : tags) {
                counters.computeIfAbsent("tag:" + tag, key -> new AtomicLong())
                        .incrementAndGet();
            }
        }
        counters.computeIfAbsent("total", key -> new AtomicLong()).incrementAndGet();
        persistFeedbackCounters();
    }

    /**
     * 取得某補習社的回報統計。
     *
     * @param tutoringId 補習社 id
     * @param prefix     計數鍵前綴（fee: 或 tag:）
     * @return 編碼到票數
     */
    public Map<String, Long> feedbackVotes(String tutoringId, String prefix) {
        Map<String, AtomicLong> counters = feedbackCounters.get(tutoringId);
        if (counters == null) {
            return Map.of();
        }
        Map<String, Long> votes = new ConcurrentHashMap<>(8);
        counters.forEach((key, value) -> {
            if (key.startsWith(prefix)) {
                votes.put(key.substring(prefix.length()), value.get());
            }
        });
        return votes;
    }

    /**
     * 取得某補習社的回報總數。
     *
     * @param tutoringId 補習社 id
     * @return 回報總數
     */
    public long feedbackCount(String tutoringId) {
        Map<String, AtomicLong> counters = feedbackCounters.get(tutoringId);
        if (counters == null) {
            return 0L;
        }
        AtomicLong total = counters.get("total");
        return total == null ? 0L : total.get();
    }

    private Path feedbackPath() {
        return Path.of(properties.getDataSync().getTutoringFeedbackPath());
    }

    private synchronized void persistFeedbackCounters() {
        try {
            Map<String, Map<String, Long>> plain = new ConcurrentHashMap<>(256);
            feedbackCounters.forEach((id, counters) -> {
                Map<String, Long> values = new ConcurrentHashMap<>(16);
                counters.forEach((key, value) -> values.put(key, value.get()));
                plain.put(id, values);
            });
            Path path = feedbackPath();
            Files.createDirectories(path.toAbsolutePath().getParent());
            Path tempPath = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(tempPath, objectMapper.writeValueAsString(plain),
                    StandardCharsets.UTF_8);
            Files.move(tempPath, path, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            LOGGER.warn("Failed to persist tutoring feedback counters");
        }
    }

    private void loadFeedbackCounters() {
        Path path = feedbackPath();
        if (!Files.exists(path)) {
            return;
        }
        try {
            Map<String, Map<String, Long>> plain = objectMapper.readValue(
                    Files.readString(path, StandardCharsets.UTF_8),
                    new TypeReference<Map<String, Map<String, Long>>>() {
                    });
            plain.forEach((id, counters) -> {
                Map<String, AtomicLong> values = new ConcurrentHashMap<>(16);
                counters.forEach((key, value) -> values.put(key, new AtomicLong(value)));
                feedbackCounters.put(id, values);
            });
            LOGGER.info("Tutoring feedback counters loaded, centres={}", plain.size());
        } catch (IOException exception) {
            LOGGER.warn("Failed to load tutoring feedback counters, starting empty");
        }
    }

    private String sha256(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 not available", exception);
        }
    }
}
