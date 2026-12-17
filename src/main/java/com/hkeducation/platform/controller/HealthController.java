package com.hkeducation.platform.controller;

import com.hkeducation.platform.common.result.Result;
import com.hkeducation.platform.job.store.PublicDataStore;
import com.hkeducation.platform.job.store.TutoringStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 健康檢查接口：供 Docker／雲端平台探活與部署後驗證數據同步狀態。
 *
 * @author hk-education-platform team
 */
@RestController
public class HealthController {

    /** 公共數據發布存儲。 */
    private final PublicDataStore publicDataStore;

    /** 持牌補習社存儲。 */
    private final TutoringStore tutoringStore;

    /**
     * 建立健康檢查接口。
     *
     * @param publicDataStore 公共數據發布存儲
     * @param tutoringStore   持牌補習社存儲
     */
    public HealthController(PublicDataStore publicDataStore, TutoringStore tutoringStore) {
        this.publicDataStore = publicDataStore;
        this.tutoringStore = tutoringStore;
    }

    /**
     * 返回服務狀態與已發布學校數量（0 表示首次同步尚未完成）。
     *
     * @return 健康狀態
     */
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.success(Map.of(
                "status", "UP",
                "schools", publicDataStore.currentSchools().size(),
                "lastSync", publicDataStore.lastSyncStatus(),
                "tutoring", tutoringStore.currentTutoring().size(),
                "tutoringSync", tutoringStore.lastSyncStatus()));
    }
}
