FROM gradle:8.7-jdk21 as builder
WORKDIR /build

# 🔥 더 세밀한 의존성 캐싱 (서브프로젝트별)
COPY build.gradle settings.gradle /build/
COPY common-core/build.gradle /build/common-core/
COPY common-database/build.gradle /build/common-database/
COPY common-log/build.gradle /build/common-log/
COPY server-batch/build.gradle /build/server-batch/
RUN gradle :server-batch:dependencies --no-daemon

# 🎯 필요한 소스만 복사 (전체 대신)
COPY common-core/ /build/common-core/
COPY common-database/ /build/common-database/
COPY common-log/ /build/common-log/
COPY server-batch/ /build/server-batch/

# 빌드 (기존과 동일)
RUN gradle :server-batch:clean :server-batch:build --no-daemon --parallel && \
    artifact="$(find /build/server-batch/build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' -print)" && \
    test -f "$artifact" && cp "$artifact" /build/app.jar

FROM eclipse-temurin:21-jdk-jammy
WORKDIR /app

RUN apt-get update

RUN apt-get install -y curl

COPY --from=builder /build/app.jar ./app.jar
ENV	USE_PROFILE dev

ENTRYPOINT ["java", "-Dspring.profiles.active=${USE_PROFILE}", "-jar", "/app/app.jar"]
