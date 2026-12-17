package com.hkeducation.platform.common.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.hkeducation.platform.common.config.AppProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 基於 IP 的滑動視窗限流器（Caffeine 緩存），嚴控 AI API 成本。
 *
 * <p>預設單 IP 每分鐘最多 5 次請求（可經環境變數調整）。
 * 限流鍵只在記憶體短暫保存，不落庫、不寫日誌。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class IpRateLimiter {

    /** 限流視窗長度（秒）。 */
    private static final long WINDOW_SECONDS = 60L;

    /** 緩存最大 IP 數量，防止記憶體被刷爆。 */
    private static final long MAX_CACHE_SIZE = 100_000L;

    /** 單 IP 每分鐘請求上限。 */
    private final int limitPerMinute;

    /** IP 到請求時間戳佇列的緩存。 */
    private final Cache<String, Deque<Long>> requestWindows;

    /**
     * 建立限流器。
     *
     * @param properties 應用配置
     */
    public IpRateLimiter(AppProperties properties) {
        this.limitPerMinute = properties.getAi().getRateLimitPerMinute();
        this.requestWindows = Caffeine.newBuilder()
                .maximumSize(MAX_CACHE_SIZE)
                .expireAfterAccess(Duration.ofMinutes(2))
                .build();
    }

    /**
     * 嘗試取得一次請求許可。
     *
     * @param clientIp 客戶端 IP
     * @return true 表示允許，false 表示已超限
     */
    public boolean tryAcquire(String clientIp) {
        long nowMillis = System.currentTimeMillis();
        long windowStart = nowMillis - WINDOW_SECONDS * 1000L;
        Deque<Long> window = requestWindows.get(clientIp, key -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() <= windowStart) {
                window.pollFirst();
            }
            if (window.size() >= limitPerMinute) {
                return false;
            }
            window.addLast(nowMillis);
            return true;
        }
    }

    /**
     * 取得單 IP 每分鐘請求上限。
     *
     * @return 請求上限
     */
    public int getLimitPerMinute() {
        return limitPerMinute;
    }
}
