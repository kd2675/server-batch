package com.example.batch.cron.schedule.prod;

import com.example.batch.feign.service.ServerCloudService;
import org.example.core.utils.ServerTypeUtils;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StockFlowSchedulerTest {
    @Test
    void composeScheduleFlagEnablesOnlyTheOptedInScheduler() {
        var runner = new ApplicationContextRunner()
                .withBean(ServerCloudService.class, () -> mock(ServerCloudService.class))
                .withUserConfiguration(StockFlowScheduler.class);
        runner.run(ctx -> assertThat(ctx).doesNotHaveBean(StockFlowScheduler.class));
        runner.withInitializer(ctx -> ctx.getEnvironment().getPropertySources().addFirst(
                        new SystemEnvironmentPropertySource("server-batch.env", Map.of("STOCK_FLOW_SCHEDULE", "true"))))
                .run(ctx -> assertThat(ctx).hasSingleBean(StockFlowScheduler.class));
    }

    @Test
    void schedulesStockFlowInProductionOnly() throws Exception {
        var cloud = mock(ServerCloudService.class);
        var scheduler = new StockFlowScheduler(cloud);
        try (var env = mockStatic(ServerTypeUtils.class)) {
            env.when(ServerTypeUtils::isProd).thenReturn(false);
            scheduler.collect();
            verifyNoInteractions(cloud);
            env.when(ServerTypeUtils::isProd).thenReturn(true);
            scheduler.collect();
            verify(cloud).serviceAsync(argThat(r -> "importStockFlow".equals(r.getJobType())
                    && r.getRunKey().startsWith("cron:") && r.getParameters() == null));
        }
        var schedules = StockFlowScheduler.class.getDeclaredMethod("collect").getAnnotationsByType(Scheduled.class);
        assertThat(schedules).hasSize(3).allSatisfy(s -> assertThat(s.zone()).isEqualTo("Asia/Seoul"));
    }
}
