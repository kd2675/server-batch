package com.example.batch.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
public class ServerCloudExecutorConfig {

    @Bean(name = "serverCloudTaskExecutor")
    public Executor serverCloudTaskExecutor() {
        return executor("server-cloud-feign-", 2, 6, 100);
    }

    @Bean(name = "serverCloudSynchronousExecutor")
    public Executor serverCloudSynchronousExecutor() {
        return executor("server-cloud-sync-", 2, 2, 4);
    }

    private Executor executor(String prefix, int coreSize, int maxSize, int queueSize) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(coreSize);
        executor.setMaxPoolSize(maxSize);
        executor.setQueueCapacity(queueSize);
        executor.setThreadNamePrefix(prefix);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        return executor;
    }
}
