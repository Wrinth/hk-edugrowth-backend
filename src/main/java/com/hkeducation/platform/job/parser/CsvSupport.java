package com.hkeducation.platform.job.parser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CSV 解析共用工具：支援引號包裹、引號內逗號與換行、BOM 表頭。
 *
 * @author hk-education-platform team
 */
final class CsvSupport {

    /** 未公開標記（連字號）。 */
    private static final String MISSING_DASH = "-";

    /** 未公開標記（不適用英文）。 */
    private static final String MISSING_NA = "N.A.";

    /** 未公開標記集合。 */
    private static final java.util.Set<String> MISSING_MARKERS =
            java.util.Set.of(MISSING_DASH, MISSING_NA, "不適用", "無");

    private CsvSupport() {
    }

    /**
     * 讀取 CSV 為表頭映射的行清單。
     *
     * @param inputStream 原始數據流
     * @param delimiter   分隔符（逗號或 ^）
     * @return 行映射清單
     * @throws IOException 讀取失敗時拋出
     */
    static List<Map<String, String>> readRows(InputStream inputStream, char delimiter)
            throws IOException {
        String content;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            char[] buffer = new char[8192];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, read);
            }
            content = builder.toString();
        }
        List<List<String>> records = splitRecords(content, delimiter);
        List<Map<String, String>> rows = new ArrayList<>();
        if (records.isEmpty()) {
            return rows;
        }
        List<String> header = records.get(0);
        header.replaceAll(CsvSupport::stripBom);
        for (int i = 1; i < records.size(); i++) {
            List<String> record = records.get(i);
            if (record.size() == 1 && record.get(0).isBlank()) {
                continue;
            }
            Map<String, String> row = new LinkedHashMap<>();
            for (int col = 0; col < header.size() && col < record.size(); col++) {
                row.put(header.get(col).trim(), record.get(col));
            }
            rows.add(row);
        }
        return rows;
    }

    private static List<List<String>> splitRecords(String content, char delimiter) {
        List<List<String>> records = new ArrayList<>();
        List<String> currentRecord = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            boolean isDelimiter = ch == delimiter && !inQuotes;
            boolean isNewline = (ch == '\n' || ch == '\r') && !inQuotes;
            if (ch == '"') {
                boolean escapedQuote = inQuotes && i + 1 < content.length()
                        && content.charAt(i + 1) == '"';
                if (escapedQuote) {
                    currentField.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (isDelimiter) {
                currentRecord.add(currentField.toString());
                currentField.setLength(0);
            } else if (isNewline) {
                boolean crlf = ch == '\r' && i + 1 < content.length()
                        && content.charAt(i + 1) == '\n';
                if (crlf) {
                    i++;
                }
                currentRecord.add(currentField.toString());
                currentField.setLength(0);
                records.add(currentRecord);
                currentRecord = new ArrayList<>();
            } else {
                currentField.append(ch);
            }
        }
        if (currentField.length() > 0 || !currentRecord.isEmpty()) {
            currentRecord.add(currentField.toString());
            records.add(currentRecord);
        }
        return records;
    }

    private static String stripBom(String value) {
        return value == null ? "" : value.replace("\uFEFF", "").trim();
    }

    /**
     * 空白或不適用標記轉 null。
     *
     * @param value 原始值
     * @return 清洗後值或 null
     */
    static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        boolean missing = trimmed.isEmpty()
                || MISSING_MARKERS.contains(trimmed)
                || MISSING_NA.equalsIgnoreCase(trimmed);
        return missing ? null : trimmed;
    }

    /**
     * 從文本提取首個整數金額（例如 "$42,000 分10期繳交" → 42000）。
     *
     * @param value 原始文本
     * @return 金額，未公開或無法解析時返回 null
     */
    static Integer parseMoneyOrNull(String value) {
        String cleaned = blankToNull(value);
        if (cleaned == null) {
            return null;
        }
        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("[\\d,]+").matcher(cleaned);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.valueOf(matcher.group().replace(",", ""));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * 解析師生比例文本（例如 "1:7.9" → 7.9）。
     *
     * @param value 原始文本
     * @return 每名教師對應學生數，無法解析時返回 null
     */
    static Double parseRatioOrNull(String value) {
        String cleaned = blankToNull(value);
        if (cleaned == null) {
            return null;
        }
        String[] parts = cleaned.split(":");
        try {
            return Double.valueOf(parts[parts.length - 1].trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * 解析小數，失敗返回 null。
     *
     * @param value 原始文本
     * @return 小數值或 null
     */
    static Double parseDoubleOrNull(String value) {
        String cleaned = blankToNull(value);
        if (cleaned == null) {
            return null;
        }
        try {
            return Double.valueOf(cleaned);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
