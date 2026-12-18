package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import lombok.RequiredArgsConstructor;
import org.example.core.request.BatchServiceRequest;
import org.example.core.request.Priority;
import org.example.core.utils.ServerTypeUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "stock.flow.schedule", havingValue = "true")
public class StockFlowScheduler {
    private final ServerCloudService cloud;

    @Scheduled(cron = "0 30 20 * * MON-FRI", zone = "Asia/Seoul")
    @Scheduled(cron = "0 0 22 * * MON-FRI", zone = "Asia/Seoul")
    @Scheduled(cron = "0 0 6 * * *", zone = "Asia/Seoul")
    public void collect() {
        if (!ServerTypeUtils.isProd()) return;
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        cloud.serviceAsync(BatchServiceRequest.builder().jobType("importStockFlow")
                .source("server-batch").priority(Priority.MEDIUM).requestTime(now)
                .runKey("cron:" + now.truncatedTo(ChronoUnit.MINUTES)).build());
    }
}
