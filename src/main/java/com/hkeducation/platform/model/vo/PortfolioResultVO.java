package com.hkeducation.platform.model.vo;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI 升學履歷生成結果 VO（前端展示用，禁止以 Entity 直接出接口）。
 *
 * @author hk-education-platform team
 */
public class PortfolioResultVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 中文履歷文案。 */
    private String zh;

    /** 英文履歷文案。 */
    private String en;

    /** 缺口診斷建議（中文）。 */
    private String diagnosisZh;

    /** 推薦標籤。 */
    private List<String> recommendationTags;

    /** 生成引擎：gemini-2.5-flash 或 fallback。 */
    private String engine;

    /** 是否已降級（AI 不可用時返回安全提示）。 */
    private Boolean degraded;

    /**
     * 建立降級結果：AI 不可用時的安全提示，前端應退回本地模板引擎。
     *
     * @return 降級結果
     */
    public static PortfolioResultVO degradedFallback() {
        PortfolioResultVO vo = new PortfolioResultVO();
        vo.setZh("AI 服務暫時不可用，請使用前端本地模板引擎生成履歷，或稍後再試。");
        vo.setEn("The AI service is temporarily unavailable. "
                + "Please use the local template engine or try again later.");
        vo.setDiagnosisZh("");
        vo.setRecommendationTags(List.of());
        vo.setEngine("fallback");
        vo.setDegraded(true);
        return vo;
    }

    /** @return 中文履歷文案 */
    public String getZh() {
        return zh;
    }

    /** @param zh 中文履歷文案 */
    public void setZh(String zh) {
        this.zh = zh;
    }

    /** @return 英文履歷文案 */
    public String getEn() {
        return en;
    }

    /** @param en 英文履歷文案 */
    public void setEn(String en) {
        this.en = en;
    }

    /** @return 缺口診斷建議 */
    public String getDiagnosisZh() {
        return diagnosisZh;
    }

    /** @param diagnosisZh 缺口診斷建議 */
    public void setDiagnosisZh(String diagnosisZh) {
        this.diagnosisZh = diagnosisZh;
    }

    /** @return 推薦標籤 */
    public List<String> getRecommendationTags() {
        return recommendationTags;
    }

    /** @param recommendationTags 推薦標籤 */
    public void setRecommendationTags(List<String> recommendationTags) {
        this.recommendationTags = recommendationTags;
    }

    /** @return 生成引擎 */
    public String getEngine() {
        return engine;
    }

    /** @param engine 生成引擎 */
    public void setEngine(String engine) {
        this.engine = engine;
    }

    /** @return 是否已降級 */
    public boolean isDegraded() {
        return Boolean.TRUE.equals(degraded);
    }

    /** @param degraded 是否已降級 */
    public void setDegraded(Boolean degraded) {
        this.degraded = degraded;
    }

    /**
     * 安全 toString：只輸出引擎與降級狀態，不輸出文案內容。
     *
     * @return 摘要字串
     */
    @Override
    public String toString() {
        return "PortfolioResultVO[engine=" + engine + ", degraded=" + degraded + "]";
    }
}
