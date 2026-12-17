# 香港全週期升學資訊平台 — Spring Boot 後端

Spring Boot 3.3 / Java 17。後端只做兩件事：

1. **公開數據定時同步**：從教育局／資料一線通（DATA.GOV.HK）等官方開放數據抓取清洗，輸出標準化 JSON（REST 讀取 + 靜態檔案導出）。
2. **無狀態 AI 網關**：接收前端去識別化匿名檔案，調用 Gemini 2.5 Flash 生成中英雙語升學履歷；用完即銷毀、不落庫、不記錄請求內容。

私人成長數據永遠只存用戶瀏覽器本地；後端不設用戶註冊與資料庫。
代碼遵循《阿里巴巴 Java 開發手冊》：controller/service/job/model/common 分層、DTO/VO/Entity 嚴格區分、完整 Javadoc、P3C 檢查（`mvn verify`）。

## 專案結構

```
src/main/java/com/hkeducation/platform/
├── controller/          # AiAdvisorController、PublicDataController
├── service/             # AiPortfolioService、GeminiClient（impl 在 service/impl）
├── job/                 # SchoolDataSyncJob（冪等 + 熔斷）
│   ├── parser/          # DataParserStrategy 策略 + EdbSchoolDataParser
│   └── store/           # PublicDataStore（原子發布、雜湊冪等）
├── model/
│   ├── dto/             # AnonymousProfileDTO（嚴格校驗，不含敏感字段）
│   ├── vo/              # PortfolioResultVO、SchoolVO
│   └── entity/          # SchoolEntity（禁止直接出接口）
└── common/
    ├── result/          # Result<T>、ResultCode
    ├── exception/       # BusinessException、GlobalExceptionHandler
    ├── enums/           # StageEnum、AbilityEnum、DataSourceEnum
    ├── config/          # AppProperties、TaskSchedulerConfig
    └── ratelimit/       # IpRateLimiter（Caffeine，單 IP 每分鐘 5 次）
```

## 本地運行

```bash
export GEMINI_API_KEY="你的 Gemini API Key"   # 只經環境變數，勿寫入代碼
mvn spring-boot:run
# 或打包後運行
mvn clean package && java -jar target/hk-education-platform-0.1.0.jar
```

未設定 `GEMINI_API_KEY` 時 AI 接口自動降級返回安全提示，前端退回本地模板引擎。

## Docker 部署（Zeabur / Railway / AWS Lightsail 等）

```bash
docker build -t hk-education-platform .
docker run -p 8080:8080 -e GEMINI_API_KEY="..." hk-education-platform
```

平台注入的 `PORT` 環境變數會自動生效。前端部署於 Cloudflare Pages，與後端分開。

## 環境變數

| 變數 | 預設 | 說明 |
|---|---|---|
| `GEMINI_API_KEY` | （空） | Gemini API Key，必填才啟用 AI |
| `GEMINI_MODEL` | `gemini-2.5-flash` | 模型名稱 |
| `AI_RATE_LIMIT_PER_MINUTE` | `5` | 單 IP 每分鐘請求上限 |
| `AI_MAX_INPUT_CHARS` | `4000` | 輸入總字數上限 |
| `DATA_SYNC_ENABLED` | `false` | 是否啟用官方數據同步（啟動即同步，之後每日 03:30 香港時間） |
| `EDB_SOURCE_URL` | 教育局學校位置及資料 | 主數據地址（每月更新） |
| `KGP_SOURCE_URL` | 幼稚園概覽 2026/27 | 補充計劃／學費／師生比 |
| `PSP_SOURCE_URL` | 小學概覽 2025 | 補充小一校網／學費 |
| `SSP_SOURCE_URL` | 中學概覽 2025/2026 | 補充學費 |
| `EDB_SOURCE_URL` | （空） | 教育局公開數據下載地址 |
| `DATA_OUTPUT_PATH` | `./data/public/schools.json` | 公共 JSON 導出路徑 |

## 接口

### POST /api/v1/ai/portfolio
接收匿名檔案（嚴格校驗，未定義字段如姓名／電話／照片一律拒絕），返回統一響應體：

```bash
curl -X POST http://localhost:8080/api/v1/ai/portfolio \
  -H "Content-Type: application/json" \
  -d '{"schemaVersion":1,"stage":"primary","district":"沙田區","schoolNet":"91",
       "target":"升中派位",
       "abilities":{"academic":88,"language":72,"artsSports":64,"stem":91,"service":45},
       "records":[{"title":"校際朗誦節冠軍","category":"language","date":"2026-11-01"}],
       "trackedSchools":["薄荷示範小學"]}'
```

響應 `data` 為 `PortfolioResultVO`（zh / en / diagnosisZh / recommendationTags / engine / degraded）。
前端整合時讀取 `data.zh` 與 `data.en`；`degraded=true` 時退回本地模板引擎。

### GET /api/v1/public/schools
返回目前生效的學校公開數據（VO 清單）。

### GET /api/v1/public/schools/export
下載學校公開數據 JSON 檔案。

## 測試與規範檢查

```bash
mvn test      # 單元測試（解析器、AI 服務降級與超限、IP 限流）
mvn verify    # 含阿里巴巴 P3C 規範檢查
```
