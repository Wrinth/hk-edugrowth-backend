package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.model.vo.LandmarkVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 港鐵站／大型屋苑地理映射公開接口（優化 A）。
 *
 * <p>供前端搜尋智能聯想：家長輸入站名或屋苑名，
 * 自動轉換為所屬地區與小學校網篩選。靜態映射表，
 * 與前端內置表保持一致。</p>
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/public/landmarks")
public class LandmarkController {

    /** 地標映射表。 */
    private static final List<LandmarkVO> LANDMARKS = List.of(
            new LandmarkVO("太古", "station", "東區", 14),
            new LandmarkVO("鰂魚涌", "station", "東區", 14),
            new LandmarkVO("北角", "station", "東區", 14),
            new LandmarkVO("筲箕灣", "station", "東區", 16),
            new LandmarkVO("柴灣", "station", "東區", 16),
            new LandmarkVO("銅鑼灣", "station", "灣仔區", 12),
            new LandmarkVO("灣仔", "station", "灣仔區", 12),
            new LandmarkVO("金鐘", "station", "中西區", 11),
            new LandmarkVO("中環", "station", "中西區", 11),
            new LandmarkVO("西營盤", "station", "中西區", 11),
            new LandmarkVO("堅尼地城", "station", "中西區", 11),
            new LandmarkVO("香港仔", "station", "南區", 18),
            new LandmarkVO("鴨脷洲", "station", "南區", 18),
            new LandmarkVO("尖沙咀", "station", "油尖旺區", 31),
            new LandmarkVO("佐敦", "station", "油尖旺區", 31),
            new LandmarkVO("油麻地", "station", "油尖旺區", 31),
            new LandmarkVO("旺角", "station", "油尖旺區", 32),
            new LandmarkVO("太子", "station", "油尖旺區", 32),
            new LandmarkVO("深水埗", "station", "深水埗區", 40),
            new LandmarkVO("長沙灣", "station", "深水埗區", 40),
            new LandmarkVO("荔枝角", "station", "深水埗區", 40),
            new LandmarkVO("美孚", "station", "深水埗區", 40),
            new LandmarkVO("九龍塘", "station", "九龍城區", 41),
            new LandmarkVO("樂富", "station", "黃大仙區", 45),
            new LandmarkVO("黃大仙", "station", "黃大仙區", 45),
            new LandmarkVO("鑽石山", "station", "黃大仙區", 45),
            new LandmarkVO("九龍灣", "station", "觀塘區", 46),
            new LandmarkVO("牛頭角", "station", "觀塘區", 48),
            new LandmarkVO("觀塘", "station", "觀塘區", 48),
            new LandmarkVO("藍田", "station", "觀塘區", 48),
            new LandmarkVO("油塘", "station", "觀塘區", 48),
            new LandmarkVO("荃灣", "station", "荃灣區", 62),
            new LandmarkVO("荃灣西", "station", "荃灣區", 62),
            new LandmarkVO("葵芳", "station", "葵青區", 64),
            new LandmarkVO("葵興", "station", "葵青區", 65),
            new LandmarkVO("青衣", "station", "葵青區", 66),
            new LandmarkVO("沙田", "station", "沙田區", 91),
            new LandmarkVO("大圍", "station", "沙田區", 91),
            new LandmarkVO("火炭", "station", "沙田區", 91),
            new LandmarkVO("馬鞍山", "station", "沙田區", 89),
            new LandmarkVO("大埔墟", "station", "大埔區", 84),
            new LandmarkVO("粉嶺", "station", "北區", 81),
            new LandmarkVO("上水", "station", "北區", 80),
            new LandmarkVO("元朗", "station", "元朗區", 74),
            new LandmarkVO("天水圍", "station", "元朗區", 72),
            new LandmarkVO("屯門", "station", "屯門區", 71),
            new LandmarkVO("將軍澳", "station", "西貢區", 95),
            new LandmarkVO("坑口", "station", "西貢區", 95),
            new LandmarkVO("寶琳", "station", "西貢區", 95),
            new LandmarkVO("調景嶺", "station", "西貢區", 95),
            new LandmarkVO("東涌", "station", "離島區", 98),
            new LandmarkVO("欣澳", "station", "離島區", 99),
            new LandmarkVO("太古城", "estate", "東區", 14),
            new LandmarkVO("康怡花園", "estate", "東區", 14),
            new LandmarkVO("美孚新邨", "estate", "深水埗區", 40),
            new LandmarkVO("黃埔花園", "estate", "九龍城區", 35),
            new LandmarkVO("沙田第一城", "estate", "沙田區", 91),
            new LandmarkVO("日出康城", "estate", "西貢區", 95),
            new LandmarkVO("嘉湖山莊", "estate", "元朗區", 72),
            new LandmarkVO("愉景灣", "estate", "離島區", 99),
            new LandmarkVO("又一村", "estate", "九龍城區", 41),
            new LandmarkVO("德福花園", "estate", "觀塘區", 46),
            new LandmarkVO("麗港城", "estate", "觀塘區", 48),
            new LandmarkVO("海逸豪園", "estate", "九龍城區", 35),
            new LandmarkVO("映灣園", "estate", "離島區", 98),
            new LandmarkVO("珀麗灣", "estate", "荃灣區", 62),
            new LandmarkVO("浪翠園", "estate", "荃灣區", 62),
            new LandmarkVO("新都城", "estate", "西貢區", 95));

    /**
     * 查詢地標映射（可按關鍵字過濾）。
     *
     * @param keyword 關鍵字（可選）
     * @return 地標列表
     */
    @GetMapping
    public Result<List<LandmarkVO>> landmarks(
            @RequestParam(required = false) String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return Result.success(LANDMARKS);
        }
        return Result.success(LANDMARKS.stream()
                .filter(landmark -> landmark.name().contains(keyword.trim()))
                .toList());
    }
}
