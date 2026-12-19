package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.model.vo.SchoolEnrichmentVO;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 官方概覽批量欄位組裝工具：各概覽解析器以欄位名收集公開數據，
 * 統一建成 {@link SchoolEnrichmentVO} 作為官方底層資料，
 * 讀取時由人工挖掘深度種子覆蓋同名字段。
 *
 * @author hk-education-platform team
 */
final class ProfileSupport {

    /** 長文本欄位展示上限（字元），避免概覽長文撐爆詳情頁。 */
    private static final int MAX_TEXT_LENGTH = 300;

    /** 未公開標記。 */
    private static final String MISSING_DASH = "-";

    private ProfileSupport() {
    }

    /**
     * 建立欄位收集器。
     *
     * @return 空收集器
     */
    static Map<String, Object> collector() {
        return new LinkedHashMap<>();
    }

    /**
     * 放入清洗後欄位（空白或不適用標記不放入）。
     *
     * @param collector 收集器
     * @param field     欄位名（須與 SchoolEnrichmentVO 組件同名）
     * @param value     原始值
     */
    static void put(Map<String, Object> collector, String field, String value) {
        String cleaned = clean(value);
        if (cleaned != null) {
            collector.put(field, cleaned);
        }
    }

    /**
     * 放入通用數據欄位並標記 genericFields（教育局通用日程／容量班數，
     * 非校本數據，前端須分開標示、覆蓋統計分開計）。
     *
     * @param collector 收集器
     * @param field     欄位名
     * @param value     原始值
     */
    @SuppressWarnings("unchecked")
    static void putGeneric(Map<String, Object> collector, String field, String value) {
        String cleaned = clean(value);
        if (cleaned != null) {
            collector.put(field, cleaned);
            List<String> generic = (List<String>) collector.computeIfAbsent(
                    "genericFields", key -> new ArrayList<String>());
            if (!generic.contains(field)) {
                generic.add(field);
            }
        }
    }

    /**
     * 放入數字欄位（null 不放入）。
     *
     * @param collector 收集器
     * @param field     欄位名
     * @param value     數字值
     */
    static void putNumber(Map<String, Object> collector, String field, Integer value) {
        if (value != null) {
            collector.put(field, value);
        }
    }

    /**
     * 清洗概覽文本：去 HTML 標籤、壓縮空白、截斷長文。
     *
     * @param value 原始值
     * @return 清洗後值，未公開回 null
     */
    static String clean(String value) {
        String cleaned = CsvSupport.blankToNull(value);
        if (cleaned == null) {
            return null;
        }
        cleaned = cleaned.replaceAll("(?i)<br\\s*/?>", "、")
                .replaceAll("<[^>]+>", "")
                .replaceAll("\\s+", " ")
                .trim();
        if (cleaned.isEmpty() || MISSING_DASH.equals(cleaned)) {
            return null;
        }
        if (cleaned.length() > MAX_TEXT_LENGTH) {
            cleaned = cleaned.substring(0, MAX_TEXT_LENGTH) + "…";
        }
        return cleaned;
    }

    /**
     * 以「標籤：值」片段串連非空部分。
     *
     * @param parts 片段（null 或空白自動略過）
     * @return 串連結果，全空回 null
     */
    static String join(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            String cleaned = clean(part);
            if (cleaned == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("；");
            }
            builder.append(cleaned);
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    /**
     * 把收集器建成官方底層資料（無任何欄位回 null）。
     *
     * @param collector 收集器
     * @return 官方底層資料或 null
     */
    static SchoolEnrichmentVO build(Map<String, Object> collector) {
        if (collector.isEmpty()) {
            return null;
        }
        try {
            RecordComponent[] components = SchoolEnrichmentVO.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = collector.get(components[i].getName());
            }
            Constructor<SchoolEnrichmentVO> constructor =
                    SchoolEnrichmentVO.class.getDeclaredConstructor(types);
            return constructor.newInstance(args);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("official profile build failed", exception);
        }
    }
}
