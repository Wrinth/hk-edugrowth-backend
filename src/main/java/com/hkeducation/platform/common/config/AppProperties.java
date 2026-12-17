package com.hkeducation.platform.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 應用自定義配置（application.yml 的 app 前綴）。
 *
 * <p>Gemini API Key 只經環境變數注入，禁止寫入代碼、配置檔或版本庫。</p>
 *
 * @author hk-education-platform team
 */
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** AI 網關配置。 */
    private Ai ai = new Ai();

    /** 公開數據同步配置。 */
    private DataSync dataSync = new DataSync();

    /**
     * 取得 AI 配置。
     *
     * @return AI 配置
     */
    public Ai getAi() {
        return ai;
    }

    /**
     * 設定 AI 配置。
     *
     * @param ai AI 配置
     */
    public void setAi(Ai ai) {
        this.ai = ai;
    }

    /**
     * 取得數據同步配置。
     *
     * @return 數據同步配置
     */
    public DataSync getDataSync() {
        return dataSync;
    }

    /**
     * 設定數據同步配置。
     *
     * @param dataSync 數據同步配置
     */
    public void setDataSync(DataSync dataSync) {
        this.dataSync = dataSync;
    }

    /**
     * AI 網關配置項。
     */
    public static class Ai {

        /** Gemini API Key（環境變數 GEMINI_API_KEY）。 */
        private String geminiApiKey = "";

        /** Gemini 模型名稱。 */
        private String geminiModel = "gemini-2.5-flash";

        /** Gemini API 基礎地址。 */
        private String geminiBaseUrl = "https://generativelanguage.googleapis.com";

        /** AI 調用逾時秒數。 */
        private int timeoutSeconds = 30;

        /** 單 IP 每分鐘請求上限（成本控制）。 */
        private int rateLimitPerMinute = 5;

        /** 輸入總字數上限（成本控制）。 */
        private int maxInputChars = 4000;

        /** 是否信任 X-Forwarded-For（只在可信反向代理後開啟）。 */
        private boolean trustForwardedFor = false;

        /** @return Gemini API Key */
        public String getGeminiApiKey() {
            return geminiApiKey;
        }

        /** @param geminiApiKey Gemini API Key */
        public void setGeminiApiKey(String geminiApiKey) {
            this.geminiApiKey = geminiApiKey;
        }

        /** @return Gemini 模型名稱 */
        public String getGeminiModel() {
            return geminiModel;
        }

        /** @param geminiModel Gemini 模型名稱 */
        public void setGeminiModel(String geminiModel) {
            this.geminiModel = geminiModel;
        }

        /** @return Gemini API 基礎地址 */
        public String getGeminiBaseUrl() {
            return geminiBaseUrl;
        }

        /** @param geminiBaseUrl Gemini API 基礎地址 */
        public void setGeminiBaseUrl(String geminiBaseUrl) {
            this.geminiBaseUrl = geminiBaseUrl;
        }

        /** @return AI 調用逾時秒數 */
        public int getTimeoutSeconds() {
            return timeoutSeconds;
        }

        /** @param timeoutSeconds AI 調用逾時秒數 */
        public void setTimeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }

        /** @return 單 IP 每分鐘請求上限 */
        public int getRateLimitPerMinute() {
            return rateLimitPerMinute;
        }

        /** @param rateLimitPerMinute 單 IP 每分鐘請求上限 */
        public void setRateLimitPerMinute(int rateLimitPerMinute) {
            this.rateLimitPerMinute = rateLimitPerMinute;
        }

        /** @return 輸入總字數上限 */
        public int getMaxInputChars() {
            return maxInputChars;
        }

        /** @param maxInputChars 輸入總字數上限 */
        public void setMaxInputChars(int maxInputChars) {
            this.maxInputChars = maxInputChars;
        }

        /** @return 是否信任 X-Forwarded-For */
        public boolean isTrustForwardedFor() {
            return trustForwardedFor;
        }

        /** @param trustForwardedFor 是否信任 X-Forwarded-For */
        public void setTrustForwardedFor(boolean trustForwardedFor) {
            this.trustForwardedFor = trustForwardedFor;
        }
    }

    /**
     * 公開數據同步配置項。
     */
    public static class DataSync {

        /** 是否啟用定時同步。 */
        private boolean enabled = false;

        /** 教育局「學校位置及資料」主數據下載地址。 */
        private String edbSourceUrl = "";

        /** 幼稚園概覽下載地址（選填，補充學費／師生比／計劃）。 */
        private String kindergartenProfileUrl = "";

        /** 小學概覽下載地址（選填，補充校網／學費）。 */
        private String primaryProfileUrl = "";

        /** 中學概覽下載地址（選填，補充學費）。 */
        private String secondaryProfileUrl = "";

        /** 啟用同步時是否在應用啟動後立即執行一次。 */
        private boolean runOnStartup = true;

        /** 定時任務 Cron 表達式。 */
        private String cron = "0 30 3 * * *";

        /** 公共 JSON 導出路徑。 */
        private String outputPath = "./data/public/schools.json";

        /** 連續失敗熔斷閾值。 */
        private int maxConsecutiveFailures = 3;

        /** 熔斷開啟時長（分鐘）。 */
        private int circuitOpenMinutes = 60;

        /** @return 是否啟用定時同步 */
        public boolean isEnabled() {
            return enabled;
        }

        /** @param enabled 是否啟用定時同步 */
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        /** @return 教育局公開數據下載地址 */
        public String getEdbSourceUrl() {
            return edbSourceUrl;
        }

        /** @param edbSourceUrl 教育局公開數據下載地址 */
        public void setEdbSourceUrl(String edbSourceUrl) {
            this.edbSourceUrl = edbSourceUrl;
        }

        /** @return 幼稚園概覽下載地址 */
        public String getKindergartenProfileUrl() {
            return kindergartenProfileUrl;
        }

        /** @param kindergartenProfileUrl 幼稚園概覽下載地址 */
        public void setKindergartenProfileUrl(String kindergartenProfileUrl) {
            this.kindergartenProfileUrl = kindergartenProfileUrl;
        }

        /** @return 小學概覽下載地址 */
        public String getPrimaryProfileUrl() {
            return primaryProfileUrl;
        }

        /** @param primaryProfileUrl 小學概覽下載地址 */
        public void setPrimaryProfileUrl(String primaryProfileUrl) {
            this.primaryProfileUrl = primaryProfileUrl;
        }

        /** @return 中學概覽下載地址 */
        public String getSecondaryProfileUrl() {
            return secondaryProfileUrl;
        }

        /** @param secondaryProfileUrl 中學概覽下載地址 */
        public void setSecondaryProfileUrl(String secondaryProfileUrl) {
            this.secondaryProfileUrl = secondaryProfileUrl;
        }

        /** @return 是否啟動後立即同步 */
        public boolean isRunOnStartup() {
            return runOnStartup;
        }

        /** @param runOnStartup 是否啟動後立即同步 */
        public void setRunOnStartup(boolean runOnStartup) {
            this.runOnStartup = runOnStartup;
        }

        /** @return Cron 表達式 */
        public String getCron() {
            return cron;
        }

        /** @param cron Cron 表達式 */
        public void setCron(String cron) {
            this.cron = cron;
        }

        /** @return 公共 JSON 導出路徑 */
        public String getOutputPath() {
            return outputPath;
        }

        /** @param outputPath 公共 JSON 導出路徑 */
        public void setOutputPath(String outputPath) {
            this.outputPath = outputPath;
        }

        /** @return 連續失敗熔斷閾值 */
        public int getMaxConsecutiveFailures() {
            return maxConsecutiveFailures;
        }

        /** @param maxConsecutiveFailures 連續失敗熔斷閾值 */
        public void setMaxConsecutiveFailures(int maxConsecutiveFailures) {
            this.maxConsecutiveFailures = maxConsecutiveFailures;
        }

        /** @return 熔斷開啟時長（分鐘） */
        public int getCircuitOpenMinutes() {
            return circuitOpenMinutes;
        }

        /** @param circuitOpenMinutes 熔斷開啟時長（分鐘） */
        public void setCircuitOpenMinutes(int circuitOpenMinutes) {
            this.circuitOpenMinutes = circuitOpenMinutes;
        }
    }
}
