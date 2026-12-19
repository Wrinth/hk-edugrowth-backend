package com.hkeducation.platform.service;

import com.hkeducation.platform.model.dto.SchoolQueryDTO;
import com.hkeducation.platform.model.vo.SchoolCountVO;
import com.hkeducation.platform.model.vo.SchoolMatchVO;
import com.hkeducation.platform.model.vo.SchoolMetaVO;
import com.hkeducation.platform.model.vo.SchoolPageVO;
import com.hkeducation.platform.model.vo.SchoolVO;

import java.util.List;

/**
 * 學校公開數據查詢服務（v2.9.0 後端分頁）。
 *
 * <p>承載全部篩選、排序、完整度與比較統計邏輯，語義與前端
 * filterSchools／renderSchools／詳情面板逐項對齊；Controller 只收參。
 * 參數非法時拋出業務異常（40001）。</p>
 *
 * @author hk-education-platform team
 */
public interface SchoolQueryService {

    /**
     * 取得全部學校全字段清單（舊版全量接口兼容）。
     *
     * @return 學校 VO 清單
     * @deprecated 全量回應過大，新前端改用分頁接口
     */
    @Deprecated
    List<SchoolVO> listAll();

    /**
     * 分頁查詢學校卡片。
     *
     * @param query 篩選與分頁條件
     * @return 分頁結果（含學費待核實未計入數）
     */
    SchoolPageVO page(SchoolQueryDTO query);

    /**
     * 按同一套篩選條件計數（不回傳清單）。
     *
     * @param query 篩選條件（分頁與排序欄位忽略）
     * @return 總數與學費待核實未計入數
     */
    SchoolCountVO count(SchoolQueryDTO query);

    /**
     * 按編號查詢單間學校全字段及比較統計。
     *
     * @param id 學校編號
     * @return 學校 VO（含 detailStats）；不存在時為 null
     */
    SchoolVO detail(String id);

    /**
     * 按編號批量查詢學校全字段（對比／追蹤清單用）。
     *
     * @param ids 學校編號清單（上限 10，保持輸入順序，不存在者跳過）
     * @return 學校 VO 清單
     */
    List<SchoolVO> batch(List<String> ids);

    /**
     * 取得學校數據總覽（覆蓋說明與篩選計數）。
     *
     * @return 總覽 VO
     */
    SchoolMetaVO meta();

    /**
     * 升中 Band 配對（進取／匹配／穩陣／整理中）。
     *
     * @param districts 心儀地區清單（空清單回空組別）
     * @param band 孩子 Band 傾向（1 至 3）
     * @param limitPerTier 每組回傳上限（1 至 20）
     * @return 配對結果（counts 為截取前完整數量）
     */
    SchoolMatchVO match(List<String> districts, int band, int limitPerTier);
}
