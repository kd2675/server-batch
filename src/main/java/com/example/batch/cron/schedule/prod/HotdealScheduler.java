package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import lombok.RequiredArgsConstructor;
import org.example.core.request.BatchExecuteRequest;
import org.example.core.utils.ServerTypeUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "hotdeal.schedule.enabled", havingValue = "true")
public class HotdealScheduler {
    private static final String KST = "Asia/Seoul";
    static final int INTERVAL_MINUTES = 10;
    private final ServerCloudService serverCloudService;

    @Scheduled(cron = "0 */10 7-22 * * *", zone = KST)
    public void insHotdeal() {
        dispatch(BatchExecuteRequest.insHotdealJob(), INTERVAL_MINUTES);
    }

    @Scheduled(cron = "${hotdeal.schedule.send-cron:-}", zone = KST)
    public void sendHotdeal() {
        dispatch(BatchExecuteRequest.sendHotdealJob(), INTERVAL_MINUTES);
    }

    @Scheduled(cron = "${hotdeal.schedule.remove-posts-cron:-}", zone = KST)
    public void delSentHotdealJob() {
        dispatch(BatchExecuteRequest.delSentHotdealJob(), 60);
    }

    @Scheduled(cron = "0 15 4 * * *", zone = KST)
    public void delHotdealJob() {
        dispatch(BatchExecuteRequest.delHotdealJob(), 60);
    }

    private void dispatch(BatchExecuteRequest request, int minutes) {
        if (!ServerTypeUtils.isProd()) return;
        LocalDateTime now = LocalDateTime.now(ZoneId.of(KST));
        request.setRequestTime(now);
        request.setRunKey(slot(now, minutes));
        serverCloudService.executeAsync(request);
    }

    static String slot(LocalDateTime now, int minutes) {
        return "cron:" + now.truncatedTo(ChronoUnit.MINUTES).minusMinutes(now.getMinute() % minutes);
    }
}
