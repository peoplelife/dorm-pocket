# 编译阶段：使用 Java 21 和 Maven 生成后端 JAR。
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline
# .dockerignore 排除环境凭证；运行时由服务器挂载对应配置。
COPY src ./src
RUN mvn -B -ntp -DskipTests package

# 运行阶段：只保留 Java 运行环境和编译产物。
FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 app \
    && useradd --uid 10001 --gid app --no-create-home app \
    && mkdir -p /app/config /data/uploads \
    && chown -R app:app /app /data/uploads
WORKDIR /app
COPY --from=build --chown=app:app /build/target/dorm-backend-0.1.0-SNAPSHOT.jar app.jar
USER app
EXPOSE 3000
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl --fail --silent --show-error http://127.0.0.1:3000/ > /dev/null
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
