package com.hkeducation.platform.service;

/**
 * Gemini API 客戶端抽象，便於單元測試以 Mock 替代真實調用。
 *
 * @author hk-education-platform team
 */
public interface GeminiClient {

    /**
     * 發送提示詞並取得模型回覆文本。
     *
     * <p>實現不得把提示詞內容寫入日誌（提示詞含匿名檔案數據）。</p>
     *
     * @param prompt 完整提示詞
     * @return 模型回覆文本
     * @throws IllegalStateException API Key 未設定或調用失敗時拋出
     */
    String generateText(String prompt);
}
