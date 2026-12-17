# 多階段構建：Maven 編譯 + JRE 運行，適用 Zeabur / Railway / AWS Lightsail 等 Docker 平台
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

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
