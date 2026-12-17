# 部署聯調指南

架構：前端 Cloudflare Pages（靜態）＋後端 Spring Boot Docker（已拍板 AWS Lightsail 容器服務）。
後端無資料庫、無用戶數據；唯一持久化的是官方公開學校 JSON（可隨時重新同步生成）。

## 一、後端部署（AWS Lightsail 容器服務）

規格建議：Micro（0.25 vCPU／1GB RAM）x1 節點，約 US$10/月，含 500GB 傳輸；
Nano 512MB 對 JVM＋數據同步解析偏緊。區域選 ap-southeast-1（新加坡）。

在已安裝 Docker、AWS CLI、lightsailctl 並完成 `aws configure` 的機器上：

```bash
cd backend && ./deploy/deploy-lightsail.sh ap-southeast-1
```

腳本會檢查前置工具與憑證、建立服務（已存在則跳過，建立失敗即時報錯）、
強制以 linux/amd64 構建鏡像（Lightsail 為 x86_64，Apple Silicon 預設 arm64
會部署失敗）、推送並部署，之後等待部署 ACTIVE 並自動驗證 `/health`。
GEMINI_API_KEY 可先 `export` 再跑腳本注入，或在 Lightsail 主控台部署環境
變數中加入；重新部署時腳本會自動保留既有 key，不會被覆蓋清走，key 永不
寫入任何檔案。自有域名之後在主控台綁定憑證與 DNS。

環境變數（見 `backend/.env.example`）：

| 變數 | 值 | 說明 |
|---|---|---|
| `DATA_SYNC_ENABLED` | `true` | 啟動即同步官方數據，之後每日 03:30（香港時間） |
| `GEMINI_API_KEY` | 平台密鑰管理填入 | 未填時 AI 接口自動降級，前端用本地模板 |
| `AI_TRUST_FORWARDED_FOR` | `true` | 平台反向代理之後，限流按真實用戶 IP 計算 |
| `CORS_ALLOWED_ORIGINS` | 前端域名 | 聯調期可用 `https://*.pages.dev`，正式上線收窄至自有域名 |
| `PORT` | 平台自動注入 | 無需手動設定 |

本地／自架：`cd backend && cp .env.example .env && docker compose up -d --build`

## 二、部署後驗證清單

1. `GET /health` 返回 `status: UP`；首次同步完成後 `schools` 應約 3,468（隨官方數據增減）。
2. `GET /api/v1/public/schools` 返回學校清單；幼稚園應有計劃參加狀況與學費欄位。
3. `GET /api/v1/public/schools/export` 可下載 `schools.json`。
4. `POST /api/v1/ai/portfolio` 以匿名 JSON 測試：有 Key 返回雙語履歷；無 Key 返回 `degraded: true`。
5. 連續請求 AI 接口 6 次，第 6 次應返回 429（限流生效）。
6. 瀏覽器從前端域名調用接口無 CORS 錯誤。

## 三、前端部署（Cloudflare Pages）

1. 上傳 `app/` 靜態檔案（或連接 Git 倉庫，輸出目錄設為 `app`）。
2. 解凍前端後，將 `AI_GATEWAY_ENDPOINT` 設為後端域名 + `/api/v1/ai/portfolio`，
   並改讀 `/api/v1/public/schools` 真實數據、移除虛構樣本。
3. 自有域名在 Cloudflare DNS 綁定後，同步收窄後端 `CORS_ALLOWED_ORIGINS`。

## 四、成本與安全備忘

- 後端規格：1 vCPU／512MB–1GB 記憶體足夠（JVM 已設 MaxRAMPercentage=75%）。
- Gemini 成本：IP 限流每分鐘 5 次＋輸入上限 4,000 字；另建議在 Google AI Studio 設用量警報。
- API Key 只放平台環境變數／密鑰管理，永不進前端、永不提交版本庫。
- 官方數據地址學年檔名每年更新（KGP／PSP／SSP），每年九月核對一次
  `application.yml` 預設值或以環境變數覆寫。
- 回滾：平台保留上一版鏡像即可；數據 JSON 失敗時自動保留上一版，不影響前端。
