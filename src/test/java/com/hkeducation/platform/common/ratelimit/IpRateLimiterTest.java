package com.hkeducation.platform.common.ratelimit;

import com.hkeducation.platform.common.config.AppProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * IP 限流器單元測試：單 IP 每分鐘上限與 IP 間互不影響。
 *
 * @author hk-education-platform team
 */
class IpRateLimiterTest {

    @Test
    void shouldLimitSingleIpToConfiguredQuota() {
        AppProperties properties = new AppProperties();
        properties.getAi().setRateLimitPerMinute(5);
        IpRateLimiter limiter = new IpRateLimiter(properties);

        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquire("203.0.113.1"));
        }
        assertFalse(limiter.tryAcquire("203.0.113.1"));
        // 不同 IP 互不影響
        assertTrue(limiter.tryAcquire("203.0.113.2"));
    }
}
