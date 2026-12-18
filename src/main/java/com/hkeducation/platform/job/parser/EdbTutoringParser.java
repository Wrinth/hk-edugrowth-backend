package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.model.entity.TutoringEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 教育局「提供非正規課程私立學校」名單解析器。
 *
 * <p>來源為教育局學校搜尋（級別「其他」）公開名單頁，一次請求取得全部
 * 持牌機構；上午／下午／夜校分行以「校名 + 地址」合併去重，授課時間合併顯示。
 * 地區由地址中的十八區名稱解析，課程類別按校名關鍵字保守歸類。</p>
 *
 * @author hk-education-platform team
 */
@Component
public class EdbTutoringParser {

    private static final Logger LOGGER = LoggerFactory.getLogger(EdbTutoringParser.class);

    /** 名單行模式：詳情連結（含 scrn）+ 中英文名 + 地址。 */
    private static final Pattern ROW_PATTERN = Pattern.compile(
            "schoolinfo\\.aspx\\?langno=2&scrn=(\\d+)[^>]*>\\s*([^<]+)<br />([^<]+)</a>"
                    + ".*?<div class=\"table_text_mobile_app\">([^<]+)</div>",
            Pattern.DOTALL);

    /** 授課時間後綴模式（如 [下午]、[PM]）。 */
    private static final Pattern SESSION_SUFFIX = Pattern.compile(
            "\\s*\\[(上午|下午|夜校|全日|AM|PM|EVENING|WHOLE DAY)\\]\\s*$");

    /** 十八區名稱（地址解析用，長名優先）。 */
    private static final List<String> DISTRICTS = List.of(
            "中西區", "灣仔區", "東區", "南區", "油尖旺區", "深水埗區", "九龍城區",
            "黃大仙區", "觀塘區", "荃灣區", "屯門區", "元朗區", "北區", "大埔區",
            "西貢區", "沙田區", "葵青區", "離島區");

    /** 區名簡稱映射（地址多數只寫簡稱，如「荃灣」而非「荃灣區」）。 */
    private static final Map<String, String> DISTRICT_ALIASES = Map.ofEntries(
            Map.entry("中西", "中西區"), Map.entry("灣仔", "灣仔區"),
            Map.entry("油尖旺", "油尖旺區"), Map.entry("深水埗", "深水埗區"),
            Map.entry("九龍城", "九龍城區"), Map.entry("黃大仙", "黃大仙區"),
            Map.entry("觀塘", "觀塘區"), Map.entry("荃灣", "荃灣區"),
            Map.entry("屯門", "屯門區"), Map.entry("元朗", "元朗區"),
            Map.entry("大埔", "大埔區"), Map.entry("西貢", "西貢區"),
            Map.entry("沙田", "沙田區"), Map.entry("葵青", "葵青區"),
            Map.entry("離島", "離島區"),
            Map.entry("中環", "中西區"), Map.entry("上環", "中西區"),
            Map.entry("西營盤", "中西區"), Map.entry("堅尼地城", "中西區"),
            Map.entry("半山", "中西區"), Map.entry("銅鑼灣", "灣仔區"),
            Map.entry("跑馬地", "灣仔區"), Map.entry("北角", "東區"),
            Map.entry("鰂魚涌", "東區"), Map.entry("太古", "東區"),
            Map.entry("筲箕灣", "東區"), Map.entry("柴灣", "東區"),
            Map.entry("香港仔", "南區"), Map.entry("鴨脷洲", "南區"),
            Map.entry("黃竹坑", "南區"), Map.entry("旺角", "油尖旺區"),
            Map.entry("油麻地", "油尖旺區"), Map.entry("尖沙咀", "油尖旺區"),
            Map.entry("佐敦", "油尖旺區"), Map.entry("大角咀", "油尖旺區"),
            Map.entry("長沙灣", "深水埗區"), Map.entry("荔枝角", "深水埗區"),
            Map.entry("何文田", "九龍城區"), Map.entry("紅磡", "九龍城區"),
            Map.entry("土瓜灣", "九龍城區"), Map.entry("九龍灣", "觀塘區"),
            Map.entry("牛頭角", "觀塘區"), Map.entry("藍田", "觀塘區"),
            Map.entry("上水", "北區"), Map.entry("粉嶺", "北區"),
            Map.entry("將軍澳", "西貢區"), Map.entry("馬鞍山", "沙田區"),
            Map.entry("葵涌", "葵青區"), Map.entry("青衣", "葵青區"),
            Map.entry("東涌", "離島區"), Map.entry("長洲", "離島區"));

    /** 課程類別關鍵字映射。 */
    private static final Map<String, String> CATEGORY_KEYWORDS = Map.ofEntries(
            Map.entry("補習", "補習"), Map.entry("功課", "補習"),
            Map.entry("教育中心", "補習"),
            Map.entry("專科", "補習"), Map.entry("數學", "補習"),
            Map.entry("語文", "語文"), Map.entry("英文", "語文"),
            Map.entry("英語", "語文"), Map.entry("中文", "語文"),
            Map.entry("普通話", "語文"), Map.entry("日語", "語文"),
            Map.entry("韓語", "語文"), Map.entry("法語", "語文"),
            Map.entry("音樂", "音樂"), Map.entry("琴行", "音樂"),
            Map.entry("鋼琴", "音樂"), Map.entry("小提琴", "音樂"),
            Map.entry("樂器", "音樂"), Map.entry("歌唱", "音樂"),
            Map.entry("電腦", "電腦"), Map.entry("編程", "電腦"),
            Map.entry("程式", "電腦"), Map.entry("科技", "電腦"),
            Map.entry("商科", "商科"), Map.entry("會計", "商科"),
            Map.entry("商業", "商科"), Map.entry("管理", "商科"),
            Map.entry("藝術", "藝術"), Map.entry("畫室", "藝術"),
            Map.entry("繪畫", "藝術"), Map.entry("美術", "藝術"),
            Map.entry("舞蹈", "藝術"), Map.entry("芭蕾", "藝術"));

    /**
     * 解析名單頁 HTML。
     *
     * @param html     名單頁 HTML
     * @param sourceUrl 來源網址
     * @return 合併去重後的持牌補習社清單
     */
    public List<TutoringEntity> parse(String html, String sourceUrl) {
        Map<String, TutoringEntity> merged = new LinkedHashMap<>(4096);
        Matcher matcher = ROW_PATTERN.matcher(html);
        int rows = 0;
        while (matcher.find()) {
            rows++;
            TutoringEntity entity = toEntity(matcher, sourceUrl);
            String key = entity.getNameZh() + "|" + entity.getAddressZh();
            TutoringEntity existing = merged.get(key);
            if (existing == null) {
                merged.put(key, entity);
            } else {
                mergeSession(existing, entity);
            }
        }
        LOGGER.info("EDB tutoring list parsed, rows={}, merged={}", rows, merged.size());
        return List.copyOf(merged.values());
    }

    private TutoringEntity toEntity(Matcher matcher, String sourceUrl) {
        String scrn = matcher.group(1);
        String nameZhRaw = matcher.group(2).trim();
        String nameEnRaw = matcher.group(3).trim();
        String address = matcher.group(4).trim();
        TutoringEntity entity = new TutoringEntity();
        entity.setId("tutoring-" + scrn);
        entity.setNameZh(stripSession(nameZhRaw));
        entity.setNameEn(stripSession(nameEnRaw));
        entity.setSession(extractSession(nameZhRaw));
        entity.setAddressZh(address);
        entity.setDistrict(extractDistrict(address));
        entity.setRegistrationNo(scrn.length() > 6 ? scrn.substring(0, 6) : scrn);
        entity.setCourseCategories(categorize(entity.getNameZh()));
        entity.setSource("edb-psnfc");
        entity.setSourceUrl(sourceUrl);
        entity.setUpdatedAt(LocalDate.now().toString());
        return entity;
    }

    private void mergeSession(TutoringEntity existing, TutoringEntity duplicate) {
        String session = duplicate.getSession();
        boolean missing = session != null && existing.getSession() == null;
        boolean isNew = session != null && existing.getSession() != null
                && !existing.getSession().contains(session);
        if (missing || isNew) {
            existing.setSession(existing.getSession() == null
                    ? session : existing.getSession() + "、" + session);
        }
    }

    private String stripSession(String name) {
        return SESSION_SUFFIX.matcher(name).replaceAll("").trim();
    }

    private String extractSession(String name) {
        Matcher matcher = SESSION_SUFFIX.matcher(name);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String extractDistrict(String address) {
        for (String district : DISTRICTS) {
            if (address.contains(district)) {
                return district;
            }
        }
        for (Map.Entry<String, String> alias : DISTRICT_ALIASES.entrySet()) {
            if (address.contains(alias.getKey())) {
                return alias.getValue();
            }
        }
        return null;
    }

    private List<String> categorize(String nameZh) {
        List<String> categories = new ArrayList<>();
        for (Map.Entry<String, String> entry : CATEGORY_KEYWORDS.entrySet()) {
            if (nameZh.contains(entry.getKey()) && !categories.contains(entry.getValue())) {
                categories.add(entry.getValue());
            }
        }
        if (categories.isEmpty()) {
            categories.add("其他課程");
        }
        return categories;
    }
}
