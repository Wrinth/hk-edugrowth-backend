package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.common.exception.BusinessException;
import com.hkeducation.platform.common.ratelimit.IpRateLimiter;
import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.common.result.ResultCode;
import com.hkeducation.platform.model.dto.AnonymousProfileDTO;
import com.hkeducation.platform.model.vo.PortfolioResultVO;
import com.hkeducation.platform.service.AiPortfolioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * 無狀態 AI 網關接口：接收匿名檔案，返回中英雙語履歷文案。
 *
 * <p>成本與隱私紅線：單 IP 每分鐘限流（預設 5 次）、輸入字數上限；
 * 嚴禁列印請求 DTO 內容，日誌只記請求 id、結果狀態與耗時。</p>
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AiAdvisorController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiAdvisorController.class);

    /** AI 履歷服務。 */
    private final AiPortfolioService aiPortfolioService;

    /** IP 限流器。 */
    private final IpRateLimiter ipRateLimiter;

    /** 應用配置。 */
    private final AppProperties properties;

    /**
     * 建立 AI 網關控制器。
     *
     * @param aiPortfolioService AI 履歷服務
     * @param ipRateLimiter      IP 限流器
     * @param properties         應用配置
     */
    public AiAdvisorController(AiPortfolioService aiPortfolioService,
                               IpRateLimiter ipRateLimiter,
                               AppProperties properties) {
        this.aiPortfolioService = aiPortfolioService;
        this.ipRateLimiter = ipRateLimiter;
        this.properties = properties;
    }

    /**
     * 生成升學履歷文案。
     *
     * @param profile 匿名學生檔案 DTO（嚴格校驗，不含敏感字段）
     * @param request HTTP 請求（只用於取得客戶端 IP 做限流）
     * @return 統一響應體，數據為履歷結果 VO
     */
    @PostMapping("/portfolio")
    public Result<PortfolioResultVO> generatePortfolio(
            @Valid @RequestBody AnonymousProfileDTO profile,
            HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        long startMillis = System.currentTimeMillis();
        if (!ipRateLimiter.tryAcquire(resolveClientIp(request))) {
            LOGGER.warn("AI request rate limited, requestId={}", requestId);
            throw new BusinessException(ResultCode.RATE_LIMITED);
        }
        PortfolioResultVO result = aiPortfolioService.generatePortfolio(profile);
        LOGGER.info("AI portfolio generated, requestId={}, engine={}, degraded={}, elapsedMs={}",
                requestId, result.getEngine(), result.isDegraded(),
                System.currentTimeMillis() - startMillis);
        return Result.success(result);
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (properties.getAi().isTrustForwardedFor()) {
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                return forwardedFor.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
