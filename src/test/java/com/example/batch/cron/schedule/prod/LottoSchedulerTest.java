package com.example.batch.cron.schedule.prod;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import com.example.batch.feign.service.ServerCloudService;
import org.example.core.utils.ServerTypeUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.argThat;

class LottoSchedulerTest {

    @Test
    void forwardsCheckOnlyInProduction() throws Exception {
        ServerCloudService gateway = mock(ServerCloudService.class);
        LottoScheduler scheduler = new LottoScheduler(gateway);
        try (var profiles = mockStatic(ServerTypeUtils.class)) {
            profiles.when(ServerTypeUtils::isProd).thenReturn(false);
            scheduler.checkPension();
            verifyNoInteractions(gateway);
            profiles.when(ServerTypeUtils::isProd).thenReturn(true);
            scheduler.checkPension();
            verify(gateway).serviceScheduled(argThat(request -> request.getJobType().equals("checkPension")));
            verifyNoMoreInteractions(gateway);
        }
    }

    @Test
    void checksPensionOnFridayMorningAfterTheThursdayDraw() throws Exception {
        Scheduled scheduled = LottoScheduler.class.getDeclaredMethod("checkPension")
                .getAnnotation(Scheduled.class);
        assertThat(scheduled.cron()).isEqualTo("0 5 10 * * FRI");
        assertThat(scheduled.zone()).isEqualTo("Asia/Seoul");
    }

    @Test
    void schedulesPensionPurchaseBeforeTheWeeklyLottoPurchase() throws Exception {
        Scheduled scheduled = LottoScheduler.class.getDeclaredMethod("buyPension")
                .getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("0 45 17 * * FRI");
        assertThat(scheduled.zone()).isEqualTo("Asia/Seoul");
    }
}
