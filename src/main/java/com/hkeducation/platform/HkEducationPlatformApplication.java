package com.hkeducation.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 香港全週期升學資訊平台後端入口。
 *
 * <p>後端只負責兩件事：定時同步公開學校數據輸出標準化 JSON，
 * 以及無狀態 AI 網關（匿名數據生成履歷，用完即銷毀、不落庫）。
 * 私人成長數據永遠只存用戶瀏覽器本地，後端不設用戶註冊與資料庫。</p>
 *
 * @author hk-education-platform team
 */
@SpringBootApplication
@EnableScheduling
public class HkEducationPlatformApplication {

    /**
     * 應用啟動入口。
     *
     * @param args 命令列參數
     */
    public static void main(String[] args) {
        SpringApplication.run(HkEducationPlatformApplication.class, args);
    }
}
