#!/usr/bin/env bash
# AWS Lightsail 容器服務部署腳本（在已安裝 Docker、AWS CLI、lightsailctl
# 並完成 aws configure 的機器上執行）。
# 用法：./deploy/deploy-lightsail.sh [region]
# 預設區域 ap-southeast-1（新加坡）。
# GROK_API_KEY：可先 export GROK_API_KEY=... 再跑腳本注入；
# 若之前已在主控台加入，重新部署時腳本會自動保留，不會被覆蓋清走。
set -euo pipefail

REGION="${1:-ap-southeast-1}"
SERVICE="hk-education-backend"
cd "$(dirname "$0")/.."

for cmd in docker aws lightsailctl python3 curl; do
  command -v "$cmd" >/dev/null 2>&1 || { echo "缺少 $cmd，請先安裝（lightsailctl 為 push-container-image 必需插件）"; exit 1; }
done
aws sts get-caller-identity >/dev/null 2>&1 || { echo "AWS 憑證未設定，請先執行 aws configure"; exit 1; }

echo "==> 檢查容器服務（不存在才建立）：Micro 1GB x1"
if aws lightsail get-container-services --region "$REGION" --service-name "$SERVICE" >/dev/null 2>&1; then
  echo "    服務已存在，跳過建立"
else
  # 不吞錯誤：區域未啟用、配額或權限問題要即時浮面，唔好等到後面先爆
  aws lightsail create-container-service \
    --region "$REGION" \
    --service-name "$SERVICE" \
    --power micro \
    --scale 1
fi

echo "==> 等待容器服務就緒（新建服務需數分鐘）"
for i in $(seq 1 60); do
  STATE=$(aws lightsail get-container-services --region "$REGION" --service-name "$SERVICE" \
    --query "containerServices[0].state" --output text 2>/dev/null || echo UNKNOWN)
  echo "    state=$STATE"
  case "$STATE" in READY|RUNNING) break;; esac
  [ "$i" = 60 ] && { echo "服務長時間未就緒，請到 Lightsail 主控台查看狀態"; exit 1; }
  sleep 15
done

echo "==> 本地構建鏡像（強制 linux/amd64：Lightsail 容器為 x86_64，Apple Silicon 預設 arm64 鏡像會部署失敗）"
docker build --platform linux/amd64 -t "$SERVICE:latest" .

echo "==> 推送鏡像到 Lightsail"
aws lightsail push-container-image \
  --region "$REGION" \
  --service-name "$SERVICE" \
  --label backend \
  --image "$SERVICE:latest"

# 組裝部署用的 containers JSON：保留既有 GROK_API_KEY 與
# ENRICHMENT_API_KEY（主控台加入的 key 唔會被重新部署清走），
# 本地有 export 則以本地為準。含 key 的暫存檔
# 權限 600、用完即刪，key 永不打印、永不寫入版本庫檔案。
CONTAINERS_JSON=$(mktemp)
chmod 600 "$CONTAINERS_JSON"
trap 'rm -f "$CONTAINERS_JSON"' EXIT
EXISTING_KEY=$(aws lightsail get-container-service-deployments \
  --region "$REGION" --service-name "$SERVICE" \
  --query "deployments[0].containers.backend.environment.GROK_API_KEY" \
  --output text 2>/dev/null || echo "")
[ "$EXISTING_KEY" = "None" ] && EXISTING_KEY=""
GROK_API_KEY="${GROK_API_KEY:-$EXISTING_KEY}" python3 - "$CONTAINERS_JSON" <<'PY'
EXISTING_ENRICHMENT_KEY=$(aws lightsail get-container-service-deployments \
  --region "$REGION" --service-name "$SERVICE" \
  --query "deployments[0].containers.backend.environment.ENRICHMENT_API_KEY" \
  --output text 2>/dev/null || echo "")
[ "$EXISTING_ENRICHMENT_KEY" = "None" ] && EXISTING_ENRICHMENT_KEY=""
ENRICHMENT_API_KEY="${ENRICHMENT_API_KEY:-$EXISTING_ENRICHMENT_KEY}"
export ENRICHMENT_API_KEY GROK_API_KEY
python3 - "$CONTAINERS_JSON" <<'PY'
import json, os, sys
with open("deploy/lightsail-containers.json", encoding="utf-8") as f:
    containers = json.load(f)
for name in ("GROK_API_KEY", "ENRICHMENT_API_KEY"):
    value = os.environ.get(name, "")
    if value:
        containers["backend"]["environment"][name] = value
        print(f"    {name} 已注入部署（不打印內容）")
    elif name == "GROK_API_KEY":
        print("    未設 GROK_API_KEY：AI 網關將自動降級，之後可在主控台或 export 後重跑腳本加入")
    else:
        print("    未設 ENRICHMENT_API_KEY：補充數據寫入接口將拒絕寫入，之後可在主控台或 export 後重跑腳本加入")
with open(sys.argv[1], "w", encoding="utf-8") as f:
    json.dump(containers, f)
PY

echo "==> 建立部署（環境變數見 deploy/lightsail-containers.json）"
aws lightsail create-container-service-deployment \
  --region "$REGION" \
  --service-name "$SERVICE" \
  --containers "file://$CONTAINERS_JSON" \
  --public-endpoint "file://deploy/lightsail-public-endpoint.json"

echo "==> 等待部署生效"
for i in $(seq 1 60); do
  DEPLOY_STATE=$(aws lightsail get-container-service-deployments \
    --region "$REGION" --service-name "$SERVICE" \
    --query "deployments[0].state" --output text 2>/dev/null || echo UNKNOWN)
  echo "    deployment=$DEPLOY_STATE"
  case "$DEPLOY_STATE" in
    ACTIVE) break;;
    FAILED) echo "部署失敗，請到 Lightsail 主控台查看容器日誌"; exit 1;;
  esac
  [ "$i" = 60 ] && { echo "部署長時間未生效，請到 Lightsail 主控台查看狀態"; exit 1; }
  sleep 15
done

URL=$(aws lightsail get-container-services \
  --region "$REGION" \
  --service-name "$SERVICE" \
  --query "containerServices[0].url" \
  --output text)
echo "==> 服務網址：$URL"
echo "==> 驗證 /health（首次官方數據同步需時，schools 約 3468 即完成）"
for i in $(seq 1 20); do
  if curl -fsS --max-time 10 "${URL%/}/health"; then
    echo
    echo "部署完成。把上面網址交回 Muse，即可接前端聯調。"
    exit 0
  fi
  echo "    未就緒，15 秒後重試（$i/20）"
  sleep 15
done
echo "/health 未在預期時間內回應，請到 Lightsail 主控台查看容器日誌"
exit 1
