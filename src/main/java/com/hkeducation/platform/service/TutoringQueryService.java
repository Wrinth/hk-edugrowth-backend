package com.hkeducation.platform.service;

import com.hkeducation.platform.model.dto.TutoringQueryDTO;
import com.hkeducation.platform.model.vo.TutoringLegacyPageVO;
import com.hkeducation.platform.model.vo.TutoringPageVO;
import com.hkeducation.platform.model.vo.TutoringVO;

import java.util.List;

/**
 * 持牌補習社公開數據查詢服務（v2.9.0 後端分頁）。
 *
 * <p>新分頁接口回輕量卡片；舊版接口保持原回應格式與夾取行為兼容。
 * 新接口參數非法時拋出業務異常（40001）。</p>
 *
 * @author hk-education-platform team
 */
public interface TutoringQueryService {

    /**
     * 分頁查詢補習社輕量卡片（地區多選）。
     *
     * @param query 篩選與分頁條件
     * @return 分頁結果
     */
    TutoringPageVO page(TutoringQueryDTO query);

    /**
     * 按編號批量查詢補習社全字段（對比／追蹤清單用）。
     *
     * @param ids 補習社編號清單（上限 10，保持輸入順序，不存在者跳過）
     * @return 補習社 VO 清單
     */
    List<TutoringVO> batch(List<String> ids);

    /**
     * 舊版分頁查詢（單一地區、全字段、頁碼自動夾取，兼容既有前端）。
     *
     * @param district 地區（可選）
     * @param keyword 名稱關鍵字（可選）
     * @param category 課程類別（可選）
     * @param page 頁碼（由 0 開始，負數夾取為 0）
     * @param size 每頁數量（夾取至 1 至 100）
     * @return 舊版分頁結果
     */
    TutoringLegacyPageVO legacyPage(String district, String keyword, String category,
                                    int page, int size);

    /**
     * 按編號查詢單間補習社全字段。
     *
     * @param id 補習社編號
     * @return 補習社 VO；不存在時為 null
     */
    TutoringVO detail(String id);
}
