package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.model.vo.LandmarkVO;
import com.hkeducation.platform.service.LandmarkCatalog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 港鐵站／大型屋苑地理映射公開接口（優化 A）。
 *
 * <p>供前端搜尋智能聯想：家長輸入站名或屋苑名，
 * 自動轉換為所屬地區與小學校網篩選。映射表見
 * {@link LandmarkCatalog}，與前端內置表及學校地標篩選共用。</p>
 *
 * @author hk-education-platform team
 */
@RestController
@RequestMapping("/api/v1/public/landmarks")
public class LandmarkController {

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
            return Result.success(LandmarkCatalog.all());
        }
        return Result.success(LandmarkCatalog.all().stream()
                .filter(landmark -> landmark.name().contains(keyword.trim()))
                .toList());
    }
}
