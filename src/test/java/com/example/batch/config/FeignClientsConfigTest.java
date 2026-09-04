package com.example.batch.config;

import feign.Request;
import feign.Retryer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FeignClientsConfigTest {

    private final FeignClientsConfig config = new FeignClientsConfig();

    @Test
    void doesNotRetryNonIdempotentBatchRequests() {
        assertThat(config.serverCloudRetryer()).isSameAs(Retryer.NEVER_RETRY);
    }

    @Test
    void allowsTheSeleniumPurchaseFlowToFinishBeforeReadTimeout() {
        Request.Options options = config.serverCloudRequestOptions();

        assertThat(options.connectTimeoutMillis()).isEqualTo(10_000);
        assertThat(options.readTimeoutMillis()).isEqualTo(60_000);
    }
}
