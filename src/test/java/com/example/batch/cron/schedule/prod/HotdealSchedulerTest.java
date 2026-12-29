package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HotdealSchedulerTest {
    private static final String SEND_CRON = "0 2/5 7-22 * * *";
    @EnableScheduling
    static class LocalScheduling {}

    @Test
    void scheduledTasksStayOffUntilEachIsEnabled() {
        var runner = new ApplicationContextRunner()
                .withUserConfiguration(LocalScheduling.class, HotdealScheduler.class)
                .withBean(ServerCloudService.class, () -> mock(ServerCloudService.class));
        runner.run(context -> assertThat(context).doesNotHaveBean(HotdealScheduler.class));
        var collection = runner.withPropertyValues("hotdeal.schedule.enabled=true");
        collection.run(context -> assertThat(context.getBean(ScheduledAnnotationBeanPostProcessor.class)
                .getScheduledTasks()).hasSize(2));
        collection.withPropertyValues("hotdeal.schedule.send-cron=" + SEND_CRON,
                "hotdeal.schedule.remove-posts-cron=0 4/15 * * * *").run(context ->
                assertThat(context.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks()).hasSize(4));
    }

    @Test
    void sendsTwoMinutesAfterEveryCollectionWithDistinctRunKeysAndCoversTheFinalOne() throws Exception {
        var collect = CronExpression.parse(HotdealScheduler.class.getMethod("insHotdeal").getAnnotation(Scheduled.class).cron());
        var send = CronExpression.parse(SEND_CRON);
        var start = LocalDateTime.of(2026, 12, 29, 7, 2);
        LocalDateTime previous = start.minusHours(1);
        for (int i = 0; i < 192; i++) {
            var next = send.next(previous);
            assertThat(next).isEqualTo(start.plusMinutes(i * 5L)).isEqualTo(collect.next(previous).plusMinutes(2));
            assertThat(HotdealScheduler.slot(next, HotdealScheduler.INTERVAL_MINUTES))
                    .isEqualTo(HotdealScheduler.slot(next.plusMinutes(2), HotdealScheduler.INTERVAL_MINUTES))
                    .isNotEqualTo(HotdealScheduler.slot(previous, HotdealScheduler.INTERVAL_MINUTES));
            previous = next;
        }
        assertThat(previous).isEqualTo("2026-12-29T22:57");
        assertThat(send.next(previous)).isEqualTo(start.plusDays(1));
    }

    @Test
    void concurrentRequestsShareTheKoreanFiveMinuteSlot() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 29, 10, 30, 1);
        assertThat(HotdealScheduler.slot(now, 5)).isEqualTo("cron:2026-12-29T10:30");
        assertThat(HotdealScheduler.slot(now.plusMinutes(4).plusSeconds(58), 5)).isEqualTo(HotdealScheduler.slot(now, 5));
        assertThat(HotdealScheduler.slot(now.plusMinutes(5), 5)).isNotEqualTo(HotdealScheduler.slot(now, 5));
    }

    @Test
    void collectsOnlyInTheExistingDaytimeWindowAndRequiresOptInForSendingOrRemovingPosts() throws Exception {
        Scheduled collect = HotdealScheduler.class.getMethod("insHotdeal").getAnnotation(Scheduled.class);
        assertThat(collect.zone()).isEqualTo("Asia/Seoul");
        var cron = CronExpression.parse(collect.cron());
        assertThat(cron.next(LocalDateTime.of(2026, 12, 29, 22, 55))).isEqualTo("2026-12-30T07:00");
        for (String method : new String[]{"sendHotdeal", "delSentHotdealJob"}) {
            Scheduled annotation = HotdealScheduler.class.getMethod(method).getAnnotation(Scheduled.class);
            assertThat(annotation.cron()).endsWith(":-}");
        }
    }
}
