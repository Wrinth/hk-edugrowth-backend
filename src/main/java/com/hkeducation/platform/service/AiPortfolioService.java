package com.hkeducation.platform.service;

import com.hkeducation.platform.model.dto.AnonymousProfileDTO;
import com.hkeducation.platform.model.vo.PortfolioResultVO;

/**
 * 無狀態 AI 履歷服務：匿名數據進、結構化文案出，用完即銷毀、不落庫。
 *
 * @author hk-education-platform team
 */
public interface AiPortfolioService {

    /**
     * 按匿名檔案生成中英雙語升學履歷與缺口診斷。
     *
     * <p>AI 不可用時返回降級結果（安全提示），不拋出異常打斷前端流程；
     * 輸入超過字數上限時拋出業務異常以控制成本。</p>
     *
     * @param profile 匿名學生檔案 DTO
     * @return 履歷生成結果 VO
     */
    PortfolioResultVO generatePortfolio(AnonymousProfileDTO profile);
}
