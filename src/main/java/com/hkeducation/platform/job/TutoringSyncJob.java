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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    /** 抓取 User-Agent（標示用途）。 */
    private static final String USER_AGENT =
            "Mozilla/5.0 (compatible; hk-education-platform/0.1; public open data sync)";

    /** ASP.NET 表單隱藏欄位。 */
    private static final String[] HIDDEN_FIELDS =
            {"__VIEWSTATE", "__VIEWSTATEGENERATOR", "__EVENTVALIDATION"};

    /** 搜尋表單下拉欄位（留空全選）。 */
    private static final String[] DROPDOWNS =
            {"ddlDistrict", "ddlRegion", "ddlFinanceType", "ddlGender", "ddlSchlType", "ddlSession"};

    /** 搜尋表單文字欄位（留空）。 */
    private static final String[] TEXTBOXES =
            {"txtChineseName", "txtEnglishName", "txtSchoolAddress", "txtSchoolNumber", "txtSchoolRegNo"};

    /** HTTP 成功狀態碼。 */
    private static final int HTTP_OK = 200;

    /** HTTP 重定向狀態碼下限。 */
    private static final int HTTP_REDIRECT_MIN = 300;

    /** HTTP 錯誤狀態碼下限。 */
    private static final int HTTP_ERROR_MIN = 400;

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

    /**
     * 抓取教育局名單頁。該站為 ASP.NET 表單：須先 GET 取得 session 與
     * __VIEWSTATE 等隱藏欄位，再 POST 搜尋條件（level=9 其他），
     * 跟隨重定向後才得到完整名單頁。
     */
    private String fetch(String sourceUrl) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .connectTimeout(Duration.ofSeconds(FETCH_TIMEOUT_SECONDS))
                .build();
        String formPage = send(client, HttpRequest.newBuilder(URI.create(sourceUrl))
                .timeout(Duration.ofSeconds(FETCH_TIMEOUT_SECONDS))
                .header("User-Agent", USER_AGENT).GET().build());
        Map<String, String> fields = new LinkedHashMap<>();
        for (String hidden : HIDDEN_FIELDS) {
            fields.put(hidden, hiddenFieldValue(formPage, hidden));
        }
        fields.put("__EVENTTARGET", "");
        fields.put("__EVENTARGUMENT", "");
        fields.put("__LASTFOCUS", "");
        fields.put("ctl00$currentSection", "");
        String prefix = "ctl00$MainContentPlaceHolder$";
        fields.put(prefix + "ddlLevel", "9");
        for (String dropdown : DROPDOWNS) {
            fields.put(prefix + dropdown, "");
        }
        for (String textbox : TEXTBOXES) {
            fields.put(prefix + textbox, "");
        }
        fields.put(prefix + "btnSearch", "Search");
        StringBuilder body = new StringBuilder();
        fields.forEach((key, value) -> {
            if (body.length() > 0) {
                body.append('&');
            }
            body.append(URLEncoder.encode(key, StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        });
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(URI.create(sourceUrl))
                        .timeout(Duration.ofSeconds(FETCH_TIMEOUT_SECONDS))
                        .header("User-Agent", USER_AGENT)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .header("Referer", sourceUrl)
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() >= HTTP_REDIRECT_MIN && response.statusCode() < HTTP_ERROR_MIN) {
            String location = response.headers().firstValue("Location")
                    .orElseThrow(() -> new IllegalStateException("missing redirect"));
            URI target = URI.create(sourceUrl).resolve(location);
            return send(client, HttpRequest.newBuilder(target)
                    .timeout(Duration.ofSeconds(FETCH_TIMEOUT_SECONDS))
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", sourceUrl).GET().build());
        }
        if (response.statusCode() != HTTP_OK) {
            throw new IllegalStateException("tutoring source HTTP " + response.statusCode());
        }
        return response.body();
    }

    private String send(HttpClient client, HttpRequest request) throws Exception {
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != HTTP_OK) {
            throw new IllegalStateException("tutoring source HTTP " + response.statusCode());
        }
        return response.body();
    }

    private String hiddenFieldValue(String html, String name) {
        Matcher matcher = Pattern.compile(
                "name=\"" + Pattern.quote(name) + "\"[^>]*value=\"([^\"]*)\"")
                .matcher(html);
        return matcher.find() ? matcher.group(1) : "";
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
