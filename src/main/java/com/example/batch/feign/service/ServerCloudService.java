package com.example.batch.feign.service;

import com.example.batch.feign.client.ServerCloudClient;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.example.core.request.BatchExecuteRequest;
import org.example.core.request.BatchServiceRequest;
import org.example.core.request.Priority;
import org.example.core.response.base.vo.Code;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;

@Slf4j
@Service
public class ServerCloudService {
    private static final String SOURCE = "server-batch";
    private static final Logger BATCH_EVENTS = LoggerFactory.getLogger("second.operations.batch");

    private final ServerCloudClient serverCloudClient;
    private final Executor dispatchExecutor;
    private final Executor synchronousExecutor;

    public ServerCloudService(ServerCloudClient serverCloudClient,
                              @Qualifier("serverCloudTaskExecutor") Executor dispatchExecutor,
                              @Qualifier("serverCloudSynchronousExecutor") Executor synchronousExecutor) {
        this.serverCloudClient = serverCloudClient;
        this.dispatchExecutor = dispatchExecutor;
        this.synchronousExecutor = synchronousExecutor;
    }

    public void executeAsync(BatchExecuteRequest request) {
        if (request.getRunKey() == null && request.getRequestTime() != null) {
            ChronoUnit precision = isNewsCollection(request.getJobType()) ? ChronoUnit.MINUTES : ChronoUnit.SECONDS;
            request.setRunKey(scheduleKey(request.getRequestTime(), precision));
        }
        submit(dispatchExecutor, request.getJobType(), request.getRunKey(),
                () -> serverCloudClient.executeAsync(request, SOURCE));
    }

    public void execute(BatchExecuteRequest request) {
        inspect(request.getJobType(), request.getRunKey(), serverCloudClient.execute(request, SOURCE));
    }

    public void serviceAsync(BatchServiceRequest request) {
        if (request.getRunKey() == null && request.getRequestTime() != null) {
            request.setRunKey(scheduleKey(request.getRequestTime(), ChronoUnit.SECONDS));
        }
        submit(dispatchExecutor, request.getJobType(), request.getRunKey(),
                () -> serverCloudClient.serviceAsync(request, SOURCE));
    }

    public void service(BatchServiceRequest request) {
        inspect(request.getJobType(), request.getRunKey(), serverCloudClient.service(request, SOURCE));
    }

    public void serviceScheduled(BatchServiceRequest request) {
        submit(synchronousExecutor, request.getJobType(), request.getRunKey(),
                () -> serverCloudClient.service(request, SOURCE));
    }

    private String scheduleKey(LocalDateTime time, ChronoUnit precision) {
        return "cron:" + time.truncatedTo(precision);
    }

    private boolean isNewsCollection(String job) {
        return "insNewsJob".equals(job) || "insRssNewsJob".equals(job);
    }

    private void submit(Executor executor, String job, String runKey,
                        Supplier<ResponseEntity<Map<String, Object>>> request) {
        try {
            executor.execute(() -> {
                try {
                    Map<String, Object> response = inspect(job, runKey, request.get());
                    boolean skipped = response.get("code") instanceof Number code
                            && code.intValue() == Code.OK_SKIPPED.getCode();
                    BATCH_EVENTS.info("event=batch_dispatch job={} result={}", job,
                            skipped ? "SKIPPED" : "ACKNOWLEDGED");
                } catch (RuntimeException e) {
                    BATCH_EVENTS.info("event=batch_dispatch job={} result=FAILED", job);
                    log.error("Batch request failed: job={}, key={}", job, runKey, e);
                }
            });
        } catch (RejectedExecutionException e) {
            BATCH_EVENTS.info("event=batch_dispatch job={} result=REJECTED", job);
            log.error("Batch dispatch executor is full: job={}, key={}", job, runKey);
        }
    }

    private Map<String, Object> inspect(String job, String runKey, ResponseEntity<Map<String, Object>> response) {
        Map<String, Object> body = response.getBody();
        if (!response.getStatusCode().is2xxSuccessful() || body == null || !Boolean.TRUE.equals(body.get("success"))) {
            throw new IllegalStateException("Batch " + job + " was unsuccessful: HTTP " + response.getStatusCode().value());
        }
        log.info("Batch response: job={}, key={}, http={}, code={}, requestId={}, status={}", job, runKey,
                response.getStatusCode().value(), body.get("code"), body.get("requestId"), body.get("status"));
        return body;
    }

    public String executeManualBatch(String jobType, Map<String, Object> parameters) {
        try {
            BatchExecuteRequest request = BatchExecuteRequest.builder()
                    .jobType(jobType)
                    .source("health")
                    .priority(Priority.LOW)
                    .parameters(parameters)
                    .requestTime(LocalDateTime.now())
                    .build();
            return (String) inspect(jobType, null, serverCloudClient.execute(request, SOURCE)).get("requestId");
        } catch (RuntimeException e) {
            log.error("Manual batch execution failed: job={}", jobType, e);
            return null;
        }
    }
}
