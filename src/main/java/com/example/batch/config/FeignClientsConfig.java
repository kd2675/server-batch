package com.example.batch.config;

import org.springframework.beans.factory.annotation.Value;
import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;
import java.util.UUID;

@Configuration
@Slf4j
public class FeignClientsConfig {
    @Bean
    public RequestInterceptor serverCloudRequestInterceptor(@Value("${CLOUD_AUTH_HEADER_VALUE}") String gatewayHeader) {
        org.springframework.util.Assert.hasText(gatewayHeader, "CLOUD_AUTH_HEADER_VALUE is required");
        return requestTemplate -> {
            // 공통 헤더 추가
            requestTemplate.header("User-Agent", "server-batch/1.0");
            requestTemplate.header("X-Source", "server-batch");
            requestTemplate.header("X-Request-ID", generateRequestId());
            requestTemplate.header("Content-Type", "application/json");
            requestTemplate.header("Auth-header", gatewayHeader);
        };
    }

    @Bean
    public ErrorDecoder serverCloudErrorDecoder() {
        return new ServerCloudErrorDecoder();
    }

    @Bean
    public Retryer serverCloudRetryer() {
        // 구매처럼 비멱등 POST가 있으므로 네트워크 계층 자동 재시도를 금지한다.
        return Retryer.NEVER_RETRY;
    }

    @Bean
    public Request.Options serverCloudRequestOptions() {
        // Selenium 구매·영수증 검증이 완료될 때까지 동기 응답을 기다린다.
        return new Request.Options(1000 * 10, TimeUnit.MILLISECONDS, 1000 * 60, TimeUnit.MILLISECONDS, true);
    }

    @Bean
    public Logger.Level serverCloudLoggerLevel() {
        return Logger.Level.BASIC; // 인증 헤더는 기록하지 않는다.
    }

    private String generateRequestId() {
        return "batch-" + UUID.randomUUID();
    }

}

@Slf4j
class ServerCloudErrorDecoder implements ErrorDecoder {

    @Override
    public Exception decode(String methodKey, feign.Response response) {
        String message = String.format("server-cloud 호출 실패 - HTTP %s calling %s", response.status(), methodKey);

        switch (response.status()) {
            case 400:
                log.error("server-cloud Bad Request: {}", message);
                return new IllegalArgumentException("잘못된 요청 - " + message);

            case 401:
                log.error("server-cloud Unauthorized: {}", message);
                return new SecurityException("인증 실패 - " + message);

            case 403:
                log.error("server-cloud Forbidden: {}", message);
                return new SecurityException("권한 없음 - " + message);

            case 404:
                log.error("server-cloud Not Found: {}", message);
                return new IllegalStateException("리소스 없음 - " + message);

            case 429:
                log.error("server-cloud Rate Limited: {}", message);
                return new RuntimeException("요청 제한 초과 - " + message);

            case 500:
                log.error("server-cloud Internal Server Error: {}", message);
                return new RuntimeException("Gateway 내부 오류 - " + message);

            case 502:
                log.error("server-cloud Bad Gateway: {}", message);
                return new RuntimeException("Gateway 오류 - " + message);

            case 503:
                log.error("server-cloud Service Unavailable: {}", message);
                return new RuntimeException("Gateway 서비스 불가 - " + message);

            case 504:
                log.error("server-cloud Gateway Timeout: {}", message);
                return new RuntimeException("Gateway 타임아웃 - " + message);

            default:
                log.error("server-cloud Unknown Error: {}", message);
                return new RuntimeException("알 수 없는 Gateway 오류 - " + message);
        }
    }
}
