package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.request.BatchServiceRequest;
import org.example.core.utils.ServerTypeUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class LottoScheduler {
    private final ServerCloudService serverCloudService;

    @Scheduled(cron = "0 25 11 * * FRI", zone = "Asia/Seoul")
    public void orderCheck() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
            BatchServiceRequest request = BatchServiceRequest.account();

            serverCloudService.serviceScheduled(request);
        }
    }

    @Scheduled(cron = "0 55 17 * * FRI", zone = "Asia/Seoul")
    public void buy() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
            BatchServiceRequest request = BatchServiceRequest.buy();

            serverCloudService.serviceScheduled(request);
        }
    }

    @Scheduled(cron = "0 45 17 * * FRI", zone = "Asia/Seoul")
    public void buyPension() throws Exception {
        if (ServerTypeUtils.isProd()) {
            BatchServiceRequest request = BatchServiceRequest.buyPension();

            serverCloudService.serviceScheduled(request);
        }
    }

    // 목요일 추첨 결과를 다음 날 오전에 확인한다.
    @Scheduled(cron = "0 5 10 * * FRI", zone = "Asia/Seoul")
    public void checkPension() throws Exception {
        if (ServerTypeUtils.isProd()) {
            serverCloudService.serviceScheduled(BatchServiceRequest.checkPension());
        }
    }

    @Scheduled(cron = "0 0 10 * * SUN", zone = "Asia/Seoul")
    public void check() throws Exception {
        // add parameters as needed
        if (ServerTypeUtils.isProd()) {
            BatchServiceRequest request = BatchServiceRequest.check();

            serverCloudService.serviceScheduled(request);
        }
    }
}
