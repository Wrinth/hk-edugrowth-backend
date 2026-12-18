# 多階段構建：Maven 編譯 + JRE 運行，適用 Zeabur / Railway / AWS Lightsail 等 Docker 平台
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
# Maven Central 偶有 429 限流（2026-12-18 部署實例），下載失敗自動退避重試
RUN for i in 1 2 3 4 5; do \
      mvn -B -q -U dependency:go-offline && break; \
      if [ "$i" = "5" ]; then echo "Maven dependency download failed after 5 attempts"; exit 1; fi; \
      echo "Maven download failed (attempt $i/5), retrying in $((i * 20))s..."; sleep $((i * 20)); \
    done
COPY src ./src
RUN for i in 1 2 3; do \
      mvn -B -q -U clean package -DskipTests && break; \
      if [ "$i" = "3" ]; then echo "Maven package failed after 3 attempts"; exit 1; fi; \
      echo "Maven package failed (attempt $i/3), retrying in $((i * 20))s..."; sleep $((i * 20)); \
    done

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd -r app && useradd -r -g app app && mkdir -p /app/data/public && chown -R app:app /app
COPY --from=build /build/target/hk-education-platform-*.jar app.jar
USER app
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/${PORT:-8080}'
# 小規格雲端實例友善：容器記憶體比例上限
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
