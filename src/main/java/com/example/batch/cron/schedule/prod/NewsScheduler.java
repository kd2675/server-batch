package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.request.BatchExecuteRequest;
import org.example.core.request.BatchServiceRequest;
import org.example.core.request.Priority;
import org.example.core.utils.ServerTypeUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Slf4j
@RequiredArgsConstructor
@Component
public class NewsScheduler {
    private final ServerCloudService serverCloudService;

    @Scheduled(cron = "10 */5 6,7,18-22 * * *", zone = "Asia/Seoul")
    @Scheduled(cron = "10 */2 8-17 * * *", zone = "Asia/Seoul")
    public void insNewsJob() {
        if (ServerTypeUtils.isProd()) {
            var now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
            var request = BatchExecuteRequest.insNewsJob();
            request.setRequestTime(now);
            request.setRunKey("cron:" + now.truncatedTo(ChronoUnit.MINUTES));
            serverCloudService.executeAsync(request);
        }
    }

    @Scheduled(cron = "45 0,30 * * * *", zone = "Asia/Seoul")
    public void insRssNewsJob() {
        if (ServerTypeUtils.isProd()) {
            serverCloudService.executeAsync(BatchExecuteRequest.insRssNewsJob());
        }
    }

    @Scheduled(cron = "10,30,50 * 8,9,11,13,17 * * *")
    public void sendNewsJob() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
//            serverCloudService.execute(BatchExecuteRequest.sendNewsJob());
        }
    }

    @Scheduled(cron = "20 */5 * * * *")
    public void sendNewsFlashJob() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
//            serverCloudService.executeAsync(BatchExecuteRequest.sendNewsFlashJob());
        }
    }

    @Scheduled(cron = "40 * 8,11,13,17 * * *")
    public void sendNewsMarketingJob() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
//            serverCloudService.execute(BatchExecuteRequest.sendNewsMarketingJob());
        }
    }

    @Scheduled(cron = "40 * 8,9 * * *", zone = "Asia/Seoul")
    @Scheduled(cron = "40 0 10 * * *", zone = "Asia/Seoul")
    @Scheduled(cron = "40 30-59 14 * * *", zone = "Asia/Seoul")
    @Scheduled(cron = "40 * 15 * * *", zone = "Asia/Seoul")
    @Scheduled(cron = "40 0-30 16 * * *", zone = "Asia/Seoul")
    public void sendNewsStockJob() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
//            serverCloudService.execute(BatchExecuteRequest.sendNewsStockJob());
        }
    }

    @Scheduled(cron = "35 7,37 * * * *", zone = "Asia/Seoul")
    public void delNewsJob() {
        if (ServerTypeUtils.isProd()) {
            serverCloudService.executeAsync(BatchExecuteRequest.delNewsJob());
        }
    }

    @Scheduled(cron = "35 3/10 * * * *", zone = "Asia/Seoul")
    public void archiveNewsJob() {
        if (!ServerTypeUtils.isProd()) return;
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        serverCloudService.executeAsync(BatchExecuteRequest.builder()
                .jobType("archiveNewsJob").source("server-batch").priority(Priority.MEDIUM)
                .requestTime(now).runKey("cron:" + now.truncatedTo(ChronoUnit.MINUTES)).build());
    }

    @Scheduled(cron = "0 5,35 * * * *")
    public void reset() {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
            serverCloudService.serviceAsync(BatchServiceRequest.reset());
        }
    }
}
