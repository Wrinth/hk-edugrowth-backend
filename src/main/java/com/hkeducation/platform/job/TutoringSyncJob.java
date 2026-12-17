package com.hkeducation.platform.job;

import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.job.parser.EdbTutoringParser;
import com.hkeducation.platform.job.store.TutoringStore;
import com.hkeducation.platform.model.entity.TutoringEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 全港持牌補習社定時同步任務。
 *
 * <p>對接教育局「提供非正規課程私立學校」公開名單，每週同步一次；
 * 冪等發布、連續失敗熔斷、失敗保留上一版，與學校同步共用數據開關。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class TutoringSyncJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(TutoringSyncJob.class);

    /** 啟動同步最大嘗試次數。 */
    private static final int STARTUP_MAX_ATTEMPTS = 5;

    /** 啟動同步重試間隔（毫秒）。 */
    private static final long STARTUP_RETRY_DELAY_MILLIS = 60000L;

    /** 名單頁抓取逾時（秒，名單頁約 15MB）。 */
    private static final int FETCH_TIMEOUT_SECONDS = 120;

    /** 應用配置。 */
    private final AppProperties properties;

    /** 名單解析器。 */
    private final EdbTutoringParser parser;

    /** 發布存儲。 */
    private final TutoringStore store;

    /** 數據同步專用執行緒池。 */
    private final ThreadPoolExecutor dataSyncExecutor;

    /** 連續失敗次數（熔斷計數）。 */
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);

    /** 熔斷開啟至此時間。 */
    private final AtomicReference<Instant> circuitOpenUntil = new AtomicReference<>();

    /**
     * 建立同步任務。
     *
     * @param properties       應用配置
     * @param parser           名單解析器
     * @param store            發布存儲
     * @param dataSyncExecutor 數據同步專用執行緒池
     */
    public TutoringSyncJob(AppProperties properties, EdbTutoringParser parser,
                           TutoringStore store,
                           @Qualifier("dataSyncExecutor") ThreadPoolExecutor dataSyncExecutor) {
        this.properties = properties;
        this.parser = parser;
        this.store = store;
        this.dataSyncExecutor = dataSyncExecutor;
    }

    /**
     * 應用啟動後立即同步一次（失敗自動重試）。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        if (properties.getDataSync().isEnabled()
                && properties.getDataSync().isRunOnStartup()) {
            dataSyncExecutor.execute(this::syncWithStartupRetry);
        }
    }

    /**
     * 每週一凌晨 4:00（香港時間）同步持牌名單。
     */
    @Scheduled(cron = "0 0 4 * * MON", zone = "Asia/Hong_Kong")
    public void syncTutoringData() {
        if (!properties.getDataSync().isEnabled()) {
            return;
        }
        Instant openUntil = circuitOpenUntil.get();
        if (openUntil != null && Instant.now().isBefore(openUntil)) {
            LOGGER.warn("Tutoring sync circuit open, skip until {}", openUntil);
            return;
        }
        String sourceUrl = properties.getDataSync().getTutoringSourceUrl();
        try {
            String html = fetch(sourceUrl);
            List<TutoringEntity> tutoring = parser.parse(html, sourceUrl);
            boolean published = store.publish(tutoring);
            store.recordSyncStatus(published
                    ? "published:" + tutoring.size()
                    : "publish-rejected:" + tutoring.size());
            consecutiveFailures.set(0);
        } catch (Exception exception) {
            handleFailure(exception);
        }
    }

    private void syncWithStartupRetry() {
        for (int attempt = 1; attempt <= STARTUP_MAX_ATTEMPTS; attempt++) {
            syncTutoringData();
            if (!store.currentTutoring().isEmpty()) {
                return;
            }
            if (attempt < STARTUP_MAX_ATTEMPTS) {
                try {
                    Thread.sleep(STARTUP_RETRY_DELAY_MILLIS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private String fetch(String sourceUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(FETCH_TIMEOUT_SECONDS);
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        return RestClient.builder().requestFactory(requestFactory).build().get()
                .uri(sourceUrl)
                .header("User-Agent",
                        "Mozilla/5.0 (compatible; hk-education-platform/0.1; public open data sync)")
                .retrieve()
                .body(String.class);
    }

    private void handleFailure(Exception exception) {
        store.recordSyncStatus("failed:" + exception.getClass().getSimpleName());
        int failures = consecutiveFailures.incrementAndGet();
        LOGGER.error("Tutoring sync failed, consecutiveFailures={}, type={}",
                failures, exception.getClass().getSimpleName());
        if (failures >= properties.getDataSync().getMaxConsecutiveFailures()) {
            Instant openUntil = Instant.now()
                    .plus(Duration.ofMinutes(properties.getDataSync().getCircuitOpenMinutes()));
            circuitOpenUntil.set(openUntil);
            consecutiveFailures.set(0);
            LOGGER.error("Tutoring sync circuit opened until {}", openUntil);
        }
    }
}
