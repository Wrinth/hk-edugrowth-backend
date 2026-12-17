package com.hkeducation.platform.job;

import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.job.parser.DataParserStrategy;
import com.hkeducation.platform.job.parser.EdbSchoolLocationParser;
import com.hkeducation.platform.job.parser.KindergartenProfileParser;
import com.hkeducation.platform.job.parser.PrimaryProfileParser;
import com.hkeducation.platform.job.parser.SecondaryProfileParser;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import com.hkeducation.platform.job.store.PublicDataStore;
import com.hkeducation.platform.model.entity.SchoolEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 公開學校數據定時同步任務：抓取 → 策略解析 → 驗證發布。
 *
 * <p>冪等：內容未變不重複發布（見 PublicDataStore 雜湊判斷）；
 * 熔斷：連續失敗達閾值後開啟熔斷一段時間，避免對故障來源持續施壓；
 * 任何失敗都保留上一版有效數據，前端服務不受影響。</p>
 *
 * <p>合規：優先教育局／資料一線通官方開放數據；第三方來源須遵守
 * robots.txt 與使用條款、控制請求頻率，不繞過登入或付費牆。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class SchoolDataSyncJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(SchoolDataSyncJob.class);

    /** 應用配置。 */
    private final AppProperties properties;

    /** 主數據解析器（學校位置及資料）。 */
    private final EdbSchoolLocationParser locationParser;

    /** 幼稚園概覽解析器。 */
    private final KindergartenProfileParser kindergartenParser;

    /** 小學概覽解析器。 */
    private final PrimaryProfileParser primaryParser;

    /** 中學概覽解析器。 */
    private final SecondaryProfileParser secondaryParser;

    /** 概覽補充數據合併服務。 */
    private final SchoolDataMergeService mergeService;

    /** 公共數據發布存儲。 */
    private final PublicDataStore publicDataStore;

    /** 數據同步專用執行緒池。 */
    private final ThreadPoolExecutor dataSyncExecutor;

    /** 啟動同步最大嘗試次數。 */
    private static final int STARTUP_MAX_ATTEMPTS = 5;

    /** 啟動同步重試間隔（毫秒）。 */
    private static final long STARTUP_RETRY_DELAY_MILLIS = 60000L;

    /** 單一來源抓取逾時（秒）。 */
    private static final int FETCH_TIMEOUT_SECONDS = 60;

    /** 連續失敗次數（熔斷計數）。 */
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);

    /** 熔斷開啟至此時間（null 表示未熔斷）。 */
    private final AtomicReference<Instant> circuitOpenUntil = new AtomicReference<>();

    /**
     * 建立定時同步任務。
     *
     * @param properties         應用配置
     * @param locationParser     主數據解析器
     * @param kindergartenParser 幼稚園概覽解析器
     * @param primaryParser      小學概覽解析器
     * @param secondaryParser    中學概覽解析器
     * @param mergeService       合併服務
     * @param publicDataStore    公共數據發布存儲
     * @param dataSyncExecutor   數據同步專用執行緒池
     */
    public SchoolDataSyncJob(AppProperties properties,
                             EdbSchoolLocationParser locationParser,
                             KindergartenProfileParser kindergartenParser,
                             PrimaryProfileParser primaryParser,
                             SecondaryProfileParser secondaryParser,
                             SchoolDataMergeService mergeService,
                             PublicDataStore publicDataStore,
                             @Qualifier("dataSyncExecutor") ThreadPoolExecutor dataSyncExecutor) {
        this.properties = properties;
        this.locationParser = locationParser;
        this.kindergartenParser = kindergartenParser;
        this.primaryParser = primaryParser;
        this.secondaryParser = secondaryParser;
        this.mergeService = mergeService;
        this.publicDataStore = publicDataStore;
        this.dataSyncExecutor = dataSyncExecutor;
    }

    /**
     * 應用啟動後按配置立即同步一次（部署後即有數據，不必等凌晨排程）。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        if (properties.getDataSync().isEnabled()
                && properties.getDataSync().isRunOnStartup()) {
            dataSyncExecutor.execute(this::syncWithStartupRetry);
        }
    }

    private void syncWithStartupRetry() {
        for (int attempt = 1; attempt <= STARTUP_MAX_ATTEMPTS; attempt++) {
            syncSchoolData();
            if (!publicDataStore.currentSchools().isEmpty()) {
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

    /**
     * 定時同步入口（Cron 由配置控制，預設每日凌晨 3:30，香港時間）。
     */
    @Scheduled(cron = "${app.data-sync.cron:0 30 3 * * *}", zone = "Asia/Hong_Kong")
    public void syncSchoolData() {
        if (!properties.getDataSync().isEnabled()) {
            LOGGER.debug("School data sync disabled, skip");
            return;
        }
        if (isCircuitOpen()) {
            LOGGER.warn("School data sync circuit open, skip until {}", circuitOpenUntil.get());
            return;
        }
        String sourceUrl = properties.getDataSync().getEdbSourceUrl();
        if (sourceUrl == null || sourceUrl.isBlank()) {
            LOGGER.warn("EDB source URL not configured, skip sync");
            return;
        }
        try {
            List<SchoolEntity> schools = parseFromUrl(sourceUrl, locationParser);
            for (SchoolEntity school : schools) {
                school.setSourceUrl(sourceUrl);
            }
            mergeOptional(schools, properties.getDataSync().getKindergartenProfileUrl(),
                    kindergartenParser);
            mergeOptional(schools, properties.getDataSync().getPrimaryProfileUrl(),
                    primaryParser);
            mergeOptional(schools, properties.getDataSync().getSecondaryProfileUrl(),
                    secondaryParser);
            boolean published = publicDataStore.publish(schools);
            publicDataStore.recordSyncStatus(published
                    ? "published:" + schools.size()
                    : "publish-rejected:" + schools.size());
            consecutiveFailures.set(0);
            LOGGER.info("School data sync published, schools={}", schools.size());
        } catch (Exception exception) {
            handleFailure(exception);
        }
    }

    private List<SchoolEntity> parseFromUrl(String sourceUrl,
                                            DataParserStrategy parser) throws Exception {
        byte[] rawData = fetch(sourceUrl);
        try (InputStream inputStream = new ByteArrayInputStream(rawData)) {
            return parser.parse(inputStream);
        }
    }

    private void mergeOptional(List<SchoolEntity> schools, String sourceUrl,
                               DataParserStrategy parser) {
        if (sourceUrl == null || sourceUrl.isBlank()) {
            return;
        }
        try {
            mergeService.mergeEnrichment(schools, parseFromUrl(sourceUrl, parser));
        } catch (Exception exception) {
            // 概覽補充失敗不阻斷主數據發布，缺失欄位維持 null。
            LOGGER.warn("Enrichment source failed, parser={}, type={}",
                    parser.getClass().getSimpleName(),
                    exception.getClass().getSimpleName());
        }
    }

    private byte[] fetch(String sourceUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(FETCH_TIMEOUT_SECONDS);
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        return RestClient.builder().requestFactory(requestFactory).build().get()
                .uri(sourceUrl)
                .header("User-Agent", "Mozilla/5.0 (compatible; hk-education-platform/0.1; public open data sync)")
                .retrieve()
                .body(byte[].class);
    }

    private boolean isCircuitOpen() {
        Instant openUntil = circuitOpenUntil.get();
        return openUntil != null && Instant.now().isBefore(openUntil);
    }

    private void handleFailure(Exception exception) {
        publicDataStore.recordSyncStatus("failed:" + exception.getClass().getSimpleName()
                + (exception.getCause() == null ? ""
                        : "/" + exception.getCause().getClass().getSimpleName()));
        int failures = consecutiveFailures.incrementAndGet();
        LOGGER.error("School data sync failed, consecutiveFailures={}, type={}, cause={}",
                failures, exception.getClass().getSimpleName(),
                exception.getCause() == null ? "none"
                        : exception.getCause().getClass().getSimpleName()
                        + ": " + exception.getCause().getMessage());
        if (failures >= properties.getDataSync().getMaxConsecutiveFailures()) {
            Instant openUntil = Instant.now()
                    .plus(Duration.ofMinutes(properties.getDataSync().getCircuitOpenMinutes()));
            circuitOpenUntil.set(openUntil);
            consecutiveFailures.set(0);
            LOGGER.error("School data sync circuit opened until {}", openUntil);
        }
    }
}
