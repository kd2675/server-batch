package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import org.example.core.utils.ServerTypeUtils;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class NewsSchedulerTest {
    @Test
    void schedulesExactly384NaverScansIncludingWeekendsAndNoNightScans() throws Exception {
        var schedules = NewsScheduler.class.getDeclaredMethod("insNewsJob").getAnnotationsByType(Scheduled.class);
        for (int day : List.of(24, 25)) {
            var midnight = LocalDateTime.of(2027, 1, day, 0, 0);
            var expected = new ArrayList<LocalDateTime>();
            for (int hour = 6; hour < 23; hour++) {
                for (int minute = 0; minute < 60; minute += hour >= 8 && hour < 18 ? 2 : 5) {
                    expected.add(midnight.withHour(hour).withMinute(minute).withSecond(10));
                }
            }
            var actual = new ArrayList<LocalDateTime>();
            for (var schedule : schedules) {
                assertThat(schedule.zone()).isEqualTo("Asia/Seoul");
                var cron = CronExpression.parse(schedule.cron());
                for (var t = cron.next(midnight.minusSeconds(1)); t.isBefore(midnight.plusDays(1)); t = cron.next(t)) {
                    actual.add(t);
                }
            }
            assertThat(actual).hasSize(384).containsExactlyInAnyOrderElementsOf(expected);
        }
    }

    @Test
    void schedulesSixArchivesAndTwoIndependentCleanupsAwayFromRss() throws Exception {
        var cleanup = slots("delNewsJob");
        var archive = slots("archiveNewsJob");
        assertThat(cleanup).containsExactly("07:35", "37:35");
        assertThat(archive).containsExactly("03:35", "13:35", "23:35", "33:35", "43:35", "53:35");
        assertThat(slots("insRssNewsJob")).containsExactly("00:45", "30:45");
    }

    private List<String> slots(String name) throws Exception {
        var schedule = NewsScheduler.class.getDeclaredMethod(name).getAnnotation(Scheduled.class);
        assertThat(schedule.zone()).isEqualTo("Asia/Seoul");
        var cron = CronExpression.parse(schedule.cron());
        var slots = new ArrayList<String>();
        var start = LocalDateTime.of(2026, 12, 18, 23, 0);
        for (var t = cron.next(start.minusSeconds(1)); t.isBefore(start.plusHours(1)); t = cron.next(t)) {
            slots.add(t.format(java.time.format.DateTimeFormatter.ofPattern("mm:ss")));
        }
        return slots;
    }

    @Test
    void scheduledNewsTasksNeverRequestAChannelReset() throws Exception {
        var cloud = mock(ServerCloudService.class);
        var scheduler = new NewsScheduler(cloud);
        try (var server = mockStatic(ServerTypeUtils.class)) {
            server.when(ServerTypeUtils::isProd).thenReturn(true);
            for (var task : NewsScheduler.class.getDeclaredMethods()) {
                if (task.getAnnotationsByType(Scheduled.class).length > 0) {
                    task.invoke(scheduler);
                }
            }
            verify(cloud, never()).serviceAsync(argThat(request -> "reset".equals(request.getJobType())));
        }
    }

    @Test
    void dispatchesSeparateJobsInProductionOnly() {
        var cloud = mock(ServerCloudService.class);
        var scheduler = new NewsScheduler(cloud);
        try (var server = mockStatic(ServerTypeUtils.class)) {
            scheduler.insNewsJob();
            scheduler.delNewsJob();
            scheduler.archiveNewsJob();
            verifyNoInteractions(cloud);
            server.when(ServerTypeUtils::isProd).thenReturn(true);
            scheduler.insNewsJob();
            scheduler.delNewsJob();
            scheduler.archiveNewsJob();
            verify(cloud).executeAsync(argThat(r -> "insNewsJob".equals(r.getJobType())
                    && r.getRunKey().equals("cron:" + r.getRequestTime().withSecond(0).withNano(0))));
            verify(cloud).executeAsync(argThat(r -> "delNewsJob".equals(r.getJobType())));
            verify(cloud).executeAsync(argThat(r -> "archiveNewsJob".equals(r.getJobType())
                    && r.getRunKey().equals("cron:" + r.getRequestTime().withSecond(0).withNano(0))));
            verifyNoMoreInteractions(cloud);
        }
    }
}
