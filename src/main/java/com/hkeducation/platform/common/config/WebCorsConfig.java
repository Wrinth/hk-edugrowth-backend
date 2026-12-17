package com.hkeducation.platform.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 跨域配置：前端（Cloudflare Pages）與後端不同域名時必需。
 *
 * <p>允許來源由環境變數 CORS_ALLOWED_ORIGINS 控制（逗號分隔，支援
 * https://*.pages.dev 這類模式）；正式上線後應收窄至自有域名。
 * 公共數據接口只讀，AI 接口另有 IP 限流與輸入上限保護。</p>
 *
 * @author hk-education-platform team
 */
@Configuration
public class WebCorsConfig implements WebMvcConfigurer {

    /** 允許的跨域來源模式（逗號分隔）。 */
    private final String allowedOriginPatterns;

    /**
     * 建立跨域配置。
     *
     * @param allowedOriginPatterns 允許來源模式
     */
    public WebCorsConfig(
            @Value("${app.cors.allowed-origin-patterns:http://localhost:*,https://*.pages.dev}")
            String allowedOriginPatterns) {
        this.allowedOriginPatterns = allowedOriginPatterns;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(allowedOriginPatterns.split(","))
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type")
                .maxAge(3600);
    }
}
