package com.hkeducation.platform.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 補習社匿名回報請求（結構化選項，嚴禁自由文字）。
 *
 * @author hk-education-platform team
 */
public class TutoringFeedbackDTO {

    /** 學費區間編碼（FeeRangeEnum）。 */
    @NotBlank
    private String feeRange;

    /** 教學風格標籤編碼列表（TeachingTagEnum，最多 3 個）。 */
    @Size(max = 3)
    private List<String> tags;

    /** @return 學費區間編碼 */
    public String getFeeRange() { return feeRange; }

    /** @param feeRange 學費區間編碼 */
    public void setFeeRange(String feeRange) { this.feeRange = feeRange; }

    /** @return 教學風格標籤編碼列表 */
    public List<String> getTags() { return tags; }

    /** @param tags 教學風格標籤編碼列表 */
    public void setTags(List<String> tags) { this.tags = tags; }

    @Override
    public String toString() {
        return "TutoringFeedbackDTO{feeRange=" + feeRange + ", tags=" + tags + "}";
    }
}
