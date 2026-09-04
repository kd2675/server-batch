package com.example.batch.cron.schedule.prod;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import static org.assertj.core.api.Assertions.assertThat;

class LottoSchedulerTest {

    @Test
    void schedulesPensionPurchaseBeforeTheWeeklyLottoPurchase() throws Exception {
        Scheduled scheduled = LottoScheduler.class.getDeclaredMethod("buyPension")
                .getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("0 45 17 * * FRI");
        assertThat(scheduled.zone()).isEqualTo("Asia/Seoul");
    }
}
