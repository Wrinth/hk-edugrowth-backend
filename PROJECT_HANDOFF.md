# PROJECT_HANDOFF — 香港全週期升學資訊庫

最後更新：2026-12-17（前端凍結；Spring Boot 後端骨架完成）
負責人：Lai（產品拍板）／ Muse 團隊（產品經理、前端、數據／SEO、Cloud）

## 1. 產品定位與不可違反的原則

- 專為香港家長與學生而設的「全週期升學資訊庫 + 遊戲化成長規劃面板」，覆蓋 2–18 歲。
- **Local-First**：免註冊；孩子成績、獎項等私人數據只存用戶瀏覽器本地，伺服器零儲存敏感個資。
- **不需要用戶註冊資料庫，私人數據永不落庫。** 後端（2026-12-17 架構確認，取代早期「不需要 Java 後端」的說法）是獨立的 Spring Boot 服務，只做兩件事：
  1. 定時抓取與清洗公開數據（教育局、JUPAS、公開補習平台），輸出標準化 JSON 供前端讀取（靜態頁面利於 SEO）；
  2. 無狀態 AI 網關：接收前端匿名數據生成履歷與推薦，用完即銷毀、不落庫、不記錄請求內容。
  詳見第 6 節。
- 真實姓名與照片永不上傳：模組 C 由家長在前端本地填入、本地生成 PDF。
- 數據誠實：未知欄位用 `null` 顯示「未公開」，不用 0 冒充；每筆公開資料帶 `source`、`sourceUrl`、`updatedAt`、`dataStatus`；樣本數據一律虛構校名並標示「樣本」。
- UI：護眼薄荷綠 + 深海藍主色、活力暖橙行動按鈕；手機底部導航、卡片滑動對比；桌面三欄儀表板。

## 2. 已拍板決策（2026-12-16）

1. 首頁按年齡由低至高排：幼稚園 → 小學呈分試 → 中學 DSE/JUPAS。
2. 樣本數據用虛構校名跑通介面，之後才灌入真實公開數據。
3. 對比上限 3 項（手機左右滑卡、桌面並排表格）；已加入對比的按鈕顯示「移除對比」，可點擊移除。
4. Band 採用加權總分 + 百分位情景估算（傾向與信心說明），固定顯示免責聲明；原始分不直接換算 Band。
5. 學校級別包括 `pre_nursery`（學前班 N 班）與 `kindergarten`（幼稚園 K1–K3）；幼稚園欄位包括是否參加幼稚園教育計劃、半日／全日學費、師生比例、升讀小學去向。注意：學券計劃已於 2017/18 學年被幼稚園教育計劃取代，參加計劃不等於全日免費。

## 3. 目前進度

### 模組 A — 公共查詢與計算機中心 ✅ 第一版完成
- 首頁全週期入口（幼稚園／呈分試／DSE）。
- 呈分試計算機：新制 88844222（2026/27 學年小五起）與舊制 999632 版本化設定；三次成績輸入，留空不計 0 分；加權總分（滿分 3,800）、各科貢獻、Band 情景估算。
- DSE/JUPAS 計分器：以課程為單位的換算表（8.5 分制／7 分制）、Best 5、科目加權、第 6 科加分（樣本公式）、最低入學要求檢查、歷年收生分數差距。
- 學校資料庫：N 班／幼稚園／小學／中學篩選（地區、校網、參加幼稚園教育計劃、半日／全日、學費上限）、排序。
- 補習社資料庫：地區／科目／模式篩選，名師資歷與收費列示。
- 對比：學校與補習分開對比，上限 3 項；「移除對比」可點擊移除。
- 算分輸入只留頁面記憶體，重新整理即清空，不上傳、不儲存。

### 模組 B — 匿名成長儀表板（多孩切換）✅ 完成（2026-12-17）
- **多孩切換**：最多 5 個匿名檔案（預設「小孩 A」，「＋ 新增孩子」自動建立小孩 B、C…），儀表板頂部標籤列切換；每個孩子完全獨立擁有代號、階段、**所屬地區／校網**、升學目標、雷達圖數值、追蹤清單、主線任務與成績獎項記錄。可刪除目前孩子檔案（至少保留一個）。
- 儲存格式 schema v2：`{schemaVersion:2, activeChildId, children:[...]}`，存 **IndexedDB**（資料庫 `hk-education-platform`、store `kv`、key `child-profiles-v2`），同時鏡像到 LocalStorage 作後備；v1 單檔（`child-profile-v1`）會自動遷移為第一個孩子。
- 學校／補習卡片「＋ 追蹤」自動加入**當前選中孩子**的追蹤清單，提示訊息會指明孩子代號；追蹤狀態跨重新整理保留。
- 五維能力雷達圖（學術、語言、體藝、STEM、社會服務）SVG 即時渲染，滑桿自評 0–100 自動儲存。
- 升學倒數（目標日期）+ 主線任務清單（按階段模板、新增／刪除／勾選、到期日、進度條）。
- 成績與獎項記錄（五維分類），為模組 C 履歷作準備。
- **.json 存檔匯出／匯入**：匯出格式 `{app, kind:"child-profile-backup", schemaVersion:2, exportedAt, data}`，一併包含全部孩子；匯入兼容 v2 多孩與 v1 單檔，有格式驗證、覆蓋前確認、數據正規化（過濾不存在的追蹤 id、能力值夾在 0–100、孩子數夾在上限 5）。
- 刪除目前孩子／清除全部本地檔案（需確認）；介面提醒清除瀏覽器數據會刪檔、請定期備份。
- 頁面標題：「升學全週期｜香港家長升學資訊與成長規劃」。

### 模組 C — AI 升學履歷 Portfolio 與智能推薦 ✅ 前端完成（2026-12-17）
- 讀取當前選中孩子的五維雷達圖分數、成績獎項記錄、追蹤學校清單與地區／校網，組裝**去識別化匿名 JSON**（不含代號、真名、電話、照片；介面可展開查看將發送的內容）。
- 後端 AI 網關上線前，內建**本地規則模板引擎**作 Fallback 生成中英雙語文案；前端預留 `AI_GATEWAY_ENDPOINT`，網關就緒後填入端點即切換，失敗自動退回本地模板，介面流程不變。
- 文案只根據已記錄的成績獎項生成，不捏造未記錄成就；生成後可編輯，提交前須家長核對。
- **本地個人化與 PDF**：真實中英文姓名、聯絡電話與大頭照只存頁面記憶體，絕不寫入 IndexedDB、絕不上傳；重新整理或切換孩子即清除（防兄弟姊妹資料混淆）。A4 Portfolio 預覽即時合成，透過瀏覽器列印／另存 PDF 輸出（`@media print` 只印履歷頁）。
- **缺口診斷與推薦**：按最低分與次低維度 + 地區／校網給出客觀補強建議與推薦標籤；補習試堂／親子活動聯盟連結卡片位已預留（現為停用狀態，正式上線如有佣金須標示廣告）。

## 4. 檔案地圖

```
hk-education-platform/
├── PROJECT_HANDOFF.md          ← 本文件
├── docs/module-a-spec.md       ← 模組 A 規格 v0.2（頁面結構、計分原則、數據治理）
├── data/module-a-sample-data.json  ← 樣本數據 v0.2（虛構；含計分設定檔）
└── app/
    ├── index.template.html     ← 前端源碼（模組 A+B+C 單頁應用，已凍結）
    ├── build.py                ← 把 JSON 注入模板產生 index.html
    ├── index.html              ← 可直接開啟的單檔原型（勿手改，由 build.py 產生）
└── backend/                    ← Spring Boot 3.3 / Java 17 後端（見 backend/README.md）
    ├── pom.xml / Dockerfile
    └── src/main/java/com/hkeducation/platform/{controller,service,job,model,common}
```

重建原型：`cd hk-education-platform && python3 app/build.py`

## 5. 驗證方式

- JSON 結構與呈分試兩制比重總和（各 38）以 Python 斷言驗證。
- 前端 JavaScript 以 `node --check` 驗證語法。
- 模組 B 邏輯（匯入正規化、雷達圖生成、倒數日期驗證）、多孩邏輯（v1 遷移、5 孩上限、孩子間數據獨立、地區／校網保留）與模組 C 邏輯（匿名 payload 不含代號、模板文案引用真實記錄、無記錄不捏造、缺口診斷取最低分維度）以 Node 抽取函數跑單元測試。
- 預設樣本驗算值：呈分試加權分 3,302/3,800；DSE 課程甲 31.4 分。

## 6. 後端架構（2026-12-17 確認，模組 C 前置）

獨立 **Spring Boot 3.x（Java 17+）** 服務，與前端分開部署。後端不設用戶註冊、不儲存任何私人成長數據，只負責公開數據管線與 AI 網關。

### 6.1 定時任務（Cron Jobs）— 公開數據管線
- 定期從香港教育局（開放數據優先：學校位置及資料、直資學費、校網、幼稚園資料）、JUPAS／院校公布（收生分數與計分公式）、公開補習平台抓取與清洗，輸出標準化 JSON（沿用前端現有 schema：`source`、`sourceUrl`、`updatedAt`、`dataStatus`、未知欄位 `null`）供前端讀取。
- **合規邊界**：優先使用官方開放數據與公開 API；抓取第三方網站須遵守其 robots.txt 與使用條款、控制請求頻率、標示來源，不繞過登入或付費牆，不抓取個人資料。
- **冪等**：以來源 + 實體 id + 數據版本作冪等鍵，重跑同一批次不產生重複或半成品；先寫暫存、驗證通過才原子切換發布版本，失敗保留上一版 JSON。
- **熔斷與保護**：對每個外部來源設逾時、有限重試（指數退避）、熔斷器（如 Resilience4j）與限流；單一來源故障不影響其他數據與前端服務，並發出告警。
- 數據質量檢查：必填欄位、數值範圍、口徑年份（如師生比、畢業生去向）不通過者隔離並記錄，不發布誤導數據。

### 6.2 無狀態 AI 網關（Stateless AI Gateway）— 模組 C
- 接收前端傳來的匿名數據（代號、階段、地區／校網、成績獎項、雷達圖、追蹤清單），調用大模型生成中英雙語履歷文案與智能推薦，即時回傳。
- **用完即銷毀、不落庫**：請求內容不寫資料庫、不寫日誌（日誌只記請求 id、耗時、狀態碼與 token 用量）；真實姓名與照片永不傳到後端，由前端本地填入並生成 PDF。
- API key 只放雲端密鑰管理／環境變數，絕不進前端代碼或版本庫；網關設請求大小上限、頻率限制、逾時與熔斷，避免濫用與成本失控。
- 提示詞與輸出結構版本化管理；AI 生成內容須標示「AI 生成，請家長核對」，不捏造獎項與成績。

### 6.3 Java 代碼規範（阿里巴巴 Java 開發手冊）
- 嚴格遵循《阿里巴巴 Java 開發手冊（Alibaba Java Coding Guidelines）》：命名、常量、集合、並發、異常日誌、單元測試等條款；以 P3C 插件在 CI 做靜態檢查。
- 標準分層：`controller`（只做參數校驗與響應封裝）／`service`（業務邏輯）／`job`（定時任務入口，只做調度與冪等控制）／`model`（領域模型）／`common`（工具、常量、異常、響應體）。
- 嚴格區分 **DTO**（層間傳輸）／**VO**（前端展示）／**Entity**（持久化／外部數據映射），禁止 Entity 直接出接口，轉換集中管理。
- 完整 Javadoc：每個 public 類與方法註明用途、參數、返回值與異常；關鍵業務規則（計分公式、冪等鍵、熔斷策略）在註釋中寫明依據。
- 統一響應體與錯誤碼、參數校驗（Bean Validation）、全局異常處理；日誌分級且不打印敏感內容。
- 測試：Service 與 Job 核心邏輯單元測試覆蓋，外部來源以錄製樣本做契約測試，避免測試依賴真實網站。

### 6.4 技術、成本與託管拍板（2026-12-17）
- **AI 模型與成本上限**：對接 **Grok（xAI） API**；`AiAdvisorController` 實作基於 IP 的限流（Caffeine 滑動視窗，預設單 IP 每分鐘最多 5 次，`AI_RATE_LIMIT_PER_MINUTE` 可調）及輸入總字數上限（預設 4,000 字，`AI_MAX_INPUT_CHARS` 可調），嚴控成本。API Key 統一由 Spring Boot 後端環境變數 `GROK_API_KEY` 託管，絕不進前端。
- **託管與部署**：前端部署於 **Cloudflare Pages**；後端打包標準 **Docker Image**（多階段構建、非 root 運行、支援平台注入 `PORT`），可部署至 Zeabur／Railway／AWS Lightsail 等任何支援 Docker 的雲端。定時任務產出的公共 JSON 同時支援 REST API 讀取（`GET /api/v1/public/schools`）與靜態檔案導出（`GET /api/v1/public/schools/export` 及檔案原子發布）。
- **數據合規清單**：優先對接香港政府「資料一線通（DATA.GOV.HK）」及教育局（EDB）官方公開學校概覽數據；補習社數據先保留合法公開資訊與用戶回報結構，嚴格遵守 robots.txt 與使用條款，不繞過登入或付費牆。
- 仍待拍板：域名、後端 Docker 託管平台三選一、EDB 官方數據下載地址的最終字段映射。

### 6.5 後端骨架進度（2026-12-17 完成第一版，位於 `backend/`）
- 標準分層：`controller/service/job/model/common`；`pom.xml`（Spring Boot 3.3.5、Java 17、Web、Validation、Jackson、Caffeine、阿里巴巴 P3C 檢查綁定 `mvn verify`）。
- 基礎設施：統一返回體 `Result<T>` + `ResultCode`、全局異常處理（不回傳堆疊、不記錄請求內容）、強類型枚舉（Stage/Ability/DataSource）、自定義執行緒池 `TaskSchedulerConfig`（顯式參數、有界佇列、具名執行緒，禁止 Executors）。
- 模組 1 無狀態 AI 網關：`AiAdvisorController`（IP 限流、嚴格校驗）+ `AiPortfolioService`（香港升學中英雙語提示詞、Grok 調用、失敗降級安全提示）+ `AnonymousProfileDTO`（Jackson 嚴格模式拒絕姓名／電話／照片等未定義字段）→ `PortfolioResultVO`。紅線：嚴禁列印 DTO／提示詞日誌。
- 模組 2 定時任務：`SchoolDataSyncJob`（Cron、連續失敗熔斷、失敗保留上一版）+ 策略模式 `DataParserStrategy` + `EdbSchoolDataParser`（CSV 示範、未知數值 null）+ `PublicDataStore`（驗證、SHA-256 雜湊冪等、暫存檔原子切換發布）。
- 單元測試：解析器（有效／無效行、引號逗號、未知學費 null）、AI 服務（成功解析、失敗降級、超限拒絕）、IP 限流（上限與 IP 隔離）。
- **驗證完成（2026-12-17）**：`mvn test` 7/7 通過；`mvn verify` BUILD SUCCESS（含阿里巴巴 P3C 檢查，18 項違規已逐項修正：POJO 包裝類型、無默認值、安全 toString 不輸出敏感內容、equals 避空、魔法值常量化；P3C 以 maven-pmd-plugin 載入 p3c-pmd 規則集）。打包 jar 約 22MB。冒煙測試：公共數據接口正常、無 API Key 時 AI 接口降級返回、含 `realName` 敏感字段請求被 400 拒絕、單 IP 第 6 次請求起返回 429。
- **官方數據對接完成（2026-12-17）**：主數據教育局「學校位置及資料」SCH_LOC_EDB.csv（每月更新，3,468 間：幼稚園 2,136／小學 696／中學 636，含地區、資助類別、座標、授課時間、宗教、網頁）；補充數據按正規化校名合併（只填缺失、不覆蓋）：幼稚園概覽 KGP_2026（^ 分隔，934 行，配對 893，補參加幼稚園教育計劃／半日全日學費／師生比，866 間幼稚園有計劃狀況）、小學概覽 PSP 2025（507 行，配對 492，補小一校網 481 間／學費）、中學概覽 SSP 2025/2026（441 行，配對 439，補中一學費）。學費 "-" 視為未公開 null。`application.yml` 已預設四個官方地址（環境變數可覆寫，學年檔名每年核對），`DATA_SYNC_ENABLED=true` 時啟動即同步、之後每日 03:30；概覽來源失敗不阻斷主數據發布。家校會網站對非瀏覽器 UA 回 403，抓取 UA 已標示用途並保持瀏覽器相容。驗證：`mvn verify` 12 項測試全過（含 P3C 與官方數據全量整合測試 OFFICIAL_DATA_DIR）；本執行環境禁止 Java 直連外網，部署環境首次同步需確認抓取成功。前端仍凍結，待解凍後改讀公共 JSON 並移除虛構樣本。
- **Docker 部署聯調準備完成（2026-12-17）**：Dockerfile 加 HEALTHCHECK 與 JVM 記憶體比例、新增 docker-compose.yml／.env.example／.dockerignore、`GET /health`（含已發布學校數，部署後驗證首次同步）、CORS 配置（環境變數 CORS_ALLOWED_ORIGINS，預設 localhost 與 *.pages.dev，正式上線收窄至自有域名）、部署指南 docs/deployment-guide.md（平台步驟、環境變數、驗證清單、成本安全備忘）。mvn verify 全過，健康檢查與 CORS 預檢冒煙通過（允許來源 200、未允許來源 403）。本環境無 Docker，鏡像構建待部署平台驗證。Lai 已拍板後端託管 AWS Lightsail 容器服務（建議 Micro 1GB x1 約 US$10/月、區域 ap-east-1 香港），部署腳本與 JSON 已備於 backend/deploy/；待 Lai 提供 AWS 帳戶操作（或在本機執行部署腳本），域名與 Grok API Key 之後填入。
- 前端整合備註：接口返回統一響應體，前端讀取 `data.zh`／`data.en`，`data.degraded=true` 時退回本地模板引擎；前端凍結期間不改動，整合時改 `AI_GATEWAY_ENDPOINT` 與響應解包即可。

## 7. 已知限制與下一步

1. **樣本數據**：現時全部虛構。下一步接教育局開放數據（學校位置及資料、直資學費、校網、幼稚園資料）與院校公布的 JUPAS 收生分數；每筆須保留來源與年份，口徑不一的欄位（師生比、去向）須連 `definitionNote`。
2. **單檔原型**：現為單頁應用，SEO 需正式版改為靜態生成多頁（學校／課程詳情頁）+ PWA 快取；計分設定與數據 schema 已版本化，可直接沿用。
3. **發布**：未上線。前端 Cloudflare Pages + Spring Boot Docker 後端（第 6 節）；域名與後端託管平台待拍板。前端已凍結，後端骨架完成，下一步是對接 EDB 官方數據字段、部署聯調與前端網關端點切換。
4. **多孩檔案**：已支援最多 5 個；如需更多或跨裝置同步，須重新評估 Local-First 原則，不可默默改為雲端儲存。
5. 任務模板日期為通用提醒，正式版應接教育局／JUPAS 官方時間表並標示來源年份。

- **AI 網關切換 Grok（2026-12-17）**：因香港申請 Gemini API 較麻煩，Lai 拍板改用現成 xAI Grok 帳號。後端改呼叫 https://api.x.ai/v1/chat/completions（OpenAI 相容 Bearer Token），預設模型 grok-3-mini-fast（GROK_MODEL 可覆寫），環境變數 GROK_API_KEY；無狀態、不記 DTO 日誌、失敗降級與 IP 限流不變，mvn verify 全過。Lai 已填好 AWS／Cloudflare GitHub Secrets，合併 develop→main 觸發首次全自動上線。

- **MVP 正式上線與線上驗證完成（2026-12-17）**：
  - 前端正式網址：https://hk-edugrowth-web.pages.dev（Cloudflare Pages）
  - 後端正式網址：https://hk-education-backend.a1yh3wkcz9kb6.ap-southeast-1.cs.amazonlightsail.com（AWS Lightsail 新加坡 ap-southeast-1）
  - Grok 實測通過：POST /api/v1/ai/portfolio 回 engine=grok-3-mini-fast、degraded=false，成功生成中英雙語履歷。
  - 學校同步修復：根因為教育局 SCHOOL NO. 跨學校類型重複導致發布驗證拒絕（publish-rejected:3468）；已改級別前綴唯一 id＋發布去重、抓取逾時、啟動重試、/health 顯示 lastSync。修復後 schools=3,462（幼稚園 2,133／小學 696／中學 633；幼稚園計劃狀態已知 880 間、小學有校網 481 間）。
  - 待辦：GitHub main 分支保護設定；推送未自動觸發 Actions 的原因待查（目前以手動觸發同一管線部署）；撤銷臨時 PAT。

- **方向 1：全港真實補習社資料庫（2026-12-17，v1.1）**：後端新增 TutoringSyncJob 對接教育局「提供非正規課程私立學校」公開名單（學校搜尋級別「其他」，約 8,723 行，上下午／夜校以校名+地址合併去重，地區由地址解析、課程類別按校名關鍵字歸類），每週同步、SHA-256 冪等、熔斷、啟動重試；GET /api/v1/public/tutoring 支援地區／關鍵字分頁。匿名結構化回報 POST /api/v1/public/tutoring/{id}/feedback 只接受 feeRange 學費區間與 tags 中性標籤枚舉（嚴禁自由文字防誹謗），Caffeine IP 限流，只累加計數器持久化 JSON、不存個資。前端補習分頁改讀真實持牌名單（✅ 教育局持牌註冊、地區、地址、註冊編號、課程類別、回報學費區間與熱門標籤），新增「+ 報料學費/風格」彈窗（LocalStorage 防重複），徽章更新為官方公開數據版 v1.1。main 已開啟分支保護，經 develop + PR 審核合併。

## 優化 A：搜尋體驗升級（v1.2，2026-12-18）
- 港鐵站／大型屋苑地理映射表（68 個地標：站名/屋苑→18 區＋小學校網），後端 `GET /api/v1/public/landmarks?keyword=`，前端內置同一映射表做搜尋智能聯想；點擊自動篩選地區/校網，結果頂部顯示篩選標籤可一鍵清除。
- 學校頁新增「✅ 參加幼稚園教育計劃（券校）」一鍵膠囊開關，開啟自動切幼稚園級別，卡片綠色券校徽章。
- 搜尋框下熱門地標快捷標籤（九龍塘、太古城、將軍澳、沙田第一城、美孚、日出康城、券校幼稚園）橫向滑動，Zero-Typing。
- 徽章更新 v1.2。develop 已與 main 同步（sync PR 合併）。

## UX 修復 5 項（2026-12-18）
- 頂部徽章改為「全港官方公開數據」；學校列表分頁（每頁 20、上一頁/頁碼/下一頁、翻頁平滑滾動）；學校卡片顯示地址（後端 addressZh 已全量輸出：幼稚園 951/小學 667/中學 604 全部有地址，線上實測確認）；學校與補習地址統一 📍 地圖連結（Google Maps Search API + encodeURIComponent）；地區篩選升級多選 chips 含校網編號（學校與補習，附清除按鈕）。

## v1.3 算分器與儀表板升級（2026-12-18，純前端）
- DSE/JUPAS：每個課程卡片 LQ/Median/UQ 刻度條 + 📍 你的位置 + 差值文案；「只看達標（≥LQ）」過濾。
- 呈分試：提分槓桿提示（最低分主科提升 5 分的加權拉動）。
- 儀表板：按階段匹配升學關鍵日期倒數牌（參考月份，註明以教育局/考評局公布為準）+ 自訂倒數（IndexedDB，隨備份匯出入）；30 天內任務區高亮引導去履歷分頁生成 A4 Portfolio。
- 徽章「全港官方公開數據 · v1.3」。

## v1.6 深度補充數據雙層架構（2026-12-18）
- enrichment 獨立存 school-enrichment.json / tutoring-enrichment.json，教育局定時同步永不覆蓋，讀取時記憶體合併入 SchoolVO/TutoringVO.enrichment。
- POST /api/v1/internal/schools/enrichment/batch、/tutoring/enrichment/batch：X-Enrichment-Key 對比 ENRICHMENT_API_KEY（未配置拒絕寫入），冪等合併（null 不覆蓋），單批上限 200。
- 欄位全可選；口碑只收中性標籤+客觀摘要，嚴禁主觀誹謗。前端 v1.6 有數據才展示。
- 注意：Lightsail 容器檔案系統重部署可能不保留 enrichment JSON，批量填充前需確認持久化方案或保留填充批次檔可重放。

## 種子備份 + 每日挖掘工作流（2026-12-18）
- deploy script 保留/注入 ENRICHMENT_API_KEY（與 GROK 同模式）。
- 種子備份：data/enrichment/*.json（倉庫備份）同步至 src/main/resources/enrichment/ 打包入 JAR，容器啟動先載入種子再以運行期檔案覆蓋，防重置遺失。每日挖掘後將更新 JSON 提交回 develop（同步兩處）並調用線上 Batch API。
- 每日挖掘：30 間熱門學校 + 20 間知名持牌補習社，官方/公開來源，口碑只收中性標籤+客觀摘要；密鑰經安全渠道提供，嚴禁聊天明文傳送。

## v1.9 學校/補習詳情面板（2026-12-19）
- Lai 要求：已挖掘卡片不再攤開 enrichment，與未挖掘一樣簡潔（只加「深度資料」標籤），所有卡片加「查看」按鈕，點擊開大型詳情面板（手機全屏、桌面寬面板），內容豐富度對標 schooland 學校頁欄位結構（只參考欄位、不抄內容），排版用本站設計系統。
- 後端 schema 擴充（全部可選 String、未核實留空、舊種子 JSON 缺欄位兼容為 null）：學校新增 motto、mission、sponsoringBody、foundedYear、phone、email、principalName、teacherCount、classStructure、studentCount、mediumOfInstruction、languagePolicy、bandReference（須帶參考字眼，前端附非官方免責）、admissionInfo、facilities、extracurricularActivities、schoolBusInfo、lunchInfo、throughTrainInfo；補習新增 foundedYear、phone、email、branchInfo、courseDetails、classSize、trialLessonInfo、facilities、admissionInfo。VO/DTO/EnrichmentStore 冪等合併（null 不覆蓋）同步擴充，mvn verify BUILD SUCCESS。
- 前端：詳情面板分段卡片（基本資料/辦學宗旨與校訓/創校歷史/教學情況/教學語言/學費連同學段百分位條/收生安排/升學去向/校園生活/校風與口碑；補習對應分段），只顯示有數據段落，未挖掘顯示官方基本資料+「深度資料整理中，每日更新」；追蹤/對比/分享按鈕在面板頂部；✕/backdrop/ESC 關閉並恢復背景捲動。對比矩陣 enrichment 行不變。徽章 v1.9。
- 每日挖掘（50 校+50 補習）自此須按新 schema 盡量填滿上述欄位，多來源交叉核實，未核實不寫。

## v2.1 詳情面板圖表+地圖+新聞（2026-12-19）
- Lai 批准追平 schooland 圖表資訊量（只參考欄位結構，不抄內容/圖片）。後端 schema 新增可選欄位（舊種子兼容、null 不覆蓋）：學校 classCounts（格式「中一4、中二4、中三4、中四5、中五5、中六5」；小學「小一5…」；幼稚園「K1…」，前端解析成班級結構表）、classCountsYear（學年）、teacherCountNum（Integer 教師人數數字，規模百分位用，原 teacherCount 文字保留）、teacherQualificationStats（格式「教育文憑58%、學士100%、學士以上38%、特殊教育培訓30%」）、teacherExperienceStats（格式「0-4年53%、5-9年17%、10年以上30%」）、fax、supervisorName（校監/校管會主席）；補習新增 fax。
- 前端詳情面板新增：班級結構表、師資學歷/年資橫條圖（連已收錄學校全港平均對比，樣本<10 不顯示平均）、規模比較百分位（同級別已收錄學校，樣本<10 不顯示，附「規模與質素無直接關係」免責）、OpenStreetMap 嵌入地圖（SchoolVO 經緯度，lazy iframe）+ Google Maps 連結、相關新聞/YouTube 搜尋連結 chips、基本資料傳真/校監。徽章 v2.1。
- 每日挖掘須按上述格式約定填寫新欄位（家校會概覽有班級結構與師資百分比），未核實留空。

## v2.2 止血與信任基礎（2026-12-19）
- 後端 SchoolEnrichment 新增可選欄位：admissionDeadline（報名／面試截止日期，須含學年）、admissionQuota（收生名額）、admissionRequirements（收生要求）、tuitionYear（學費所屬學年）。舊種子缺欄位兼容為 null，EnrichmentStore 冪等合併同步擴充。
- 每日挖掘必須盡量填：電話、電郵、報名／面試／截止日期、名額、收生要求、學費＋學費年份；未核實留空，前端會標「待更新」＋最後核實日期（minedAt），唔好用估算填數。
- 前端：hash 獨立網址（#/school/{id}、#/tutoring/{id}、主要視圖）、分享複製連結、返回鍵處理；學費異常顯示層清洗、特殊學校標示、刪除模板式口碑段；指南／關鍵日期附來源與官方連結；術語 ? 註釋；頁腳營運者／隱私／數據來源；篩選收合與 0 結果診斷。徽章 v2.2。

## v2.3 新手父母＋升小家長報名決策閉環（2026-12-19）
- 後端 schema 新增 `openDayDate`（開放日／簡介會日期，含學年，可含 YYYY-MM-DD 供前端加入任務／倒數）、`preNurseryInfo`（N 班收生年齡／名額／學費）。每日挖掘必須盡量填：小一學額（admissionQuota）、開放日（openDayDate）、面試／收生要求（admissionRequirements）、直屬／一條龍中學（throughTrainInfo）、N 班資料（preNurseryInfo）。
- 前端：出生日期時間軸（只存本地）、步驟式揀幼稚園引導、N 班獨立標示、選校準則教學頁、查校網、自行分配計分自評（甲類必收／乙類最高 35 分）、短名單分享、首頁 6–10 歲小一入口。

## v2.5 DSE 真工具（2026-12-19）
- 真實 JUPAS 課程數據 252 門（9 院校：HKU 30、CUHK 30、HKUST 29、CityU 34、PolyU 33、HKBU 22、LingU 23、EdUHK 25、HKMU 26），來源 JUPAS 官方刊載各院校 2025 收生分數 PDF；230 門有 LQ/Median、60 門有 UQ；HKBU 官方只公布 Mean 故 LQ/Median 留 null 標待更新；quota 未逐門核實全部 null。種子存前端 data/jupas-programmes.json（build.py 注入，靜態載入免後端依賴）及後端 data/programmes/ + src/main/resources/programmes/ 同步備份（未加 API，後續可接）。
- PolyU 以加權總分（約 Best5×10）公布，formula.scoreFactor=10，科目比重未逐科核實，前端標估算。
- 前端：選修科自定義（M1/M2/應用學習/其他語言等最多4科）、按課程公式計分（best4/5/6、3C+2X、4C+2X、chinese+english+best3、比重、第六科加分、8.5/7分制）、院校/範疇/科目/關鍵字篩選、達LQ/接近篩選、按差距排序、收藏目標課程存孩子檔案（targetProgrammes）連差距與提分槓桿、「我的」目標課程清單、非JUPAS/副學位/職專/海外四資料頁、中四至中六 DSE/JUPAS 任務模板。徽章 v2.5。
- 後續挖掘：補 quota、HKBU LQ/Median（如官方公布）、PolyU/HKUST 逐科比重、課程專屬官方連結、擴充至各院校全部課程。

## v2.7.0 B類數據覆蓋（2026-12-19）
- 批量官方底層：後端 parser 擴充教育局學校位置（電話/傳真全量）、幼稚園概覽 KGP 2026/27（電話/電郵/校長校監/創校/使命/容額/師資/設施、計劃校 K1 收生安排日期、N 班年齡/收錄人數）、家校會小學概覽 2025 與中學概覽 2025/26（電話/電郵/辦學團體/校訓/宗旨/面積/教學語言/一條龍直屬聯繫/班數/師資統計/設施、中一入學準則、資助官立統一派位日期）。SchoolEntity.officialProfile 為底，讀取時 EnrichmentStore.mergeProfiles 以深度種子覆蓋、官方填缺口；SchoolVO.deepData 標人工挖掘校。新增 campusArea 欄位。校名配對正規化加強（本地/非本地課程、舊校名稱、衞/温異體字）。
- 深度種子由 84 間增至 185 間（+101：熱門校網小學 30、熱門中學 28、N 班幼稚園 43，官網來源，minedAt 2026-12-19），雙份同步。
- 前端：卡片/詳情「資料完整 X/Y／部分資料 X/Y」標示（關鍵欄位：電話/電郵/截止/名額/要求/開放日/學費年份，小學加直屬、N 班加年齡名額）；深度標籤只限 deepData；缺欄統一「待核實（最後核實：日期；官網/教育局連結）」不再「尚未核實」；對比表下半加教學語言/宗教/創校/校舍面積/辦學團體/校長/完整度行，缺格同格式；數據來源說明動態公布深度覆蓋數量；N 班卡片顯示年齡/學費（含月費文字）/名額。徽章 v2.7.0。
- 覆蓋（模擬批量+種子，2,222 間）：電話 99%、學費年份 82%、名額 81%、要求 73%、截止 71%、電郵 64%、開放日 2%。隨機非深度 15 間抽查：電話/學費年份 15/15、名額 14/15、截止 12/15、開放日 0/15——開放日無批量官方來源，未達 50% 門檻，靠每日挖掘逐批補（優先熱門校、開放日季節前加密）。N 班年齡 468/498、名額 463/498，學費數字仍靠逐間挖掘（深度 N 班 75 間年齡+學費文字齊全）。
