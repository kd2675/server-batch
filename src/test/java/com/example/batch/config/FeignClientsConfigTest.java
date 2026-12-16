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

    @Test
    void injectsGatewayHeaderWithoutLoggingItsValue() {
        var template = new feign.RequestTemplate();
        config.serverCloudRequestInterceptor("test-gateway").apply(template);
        assertThat(template.headers().get("Auth-header")).containsExactly("test-gateway");
        assertThat(config.serverCloudLoggerLevel()).isEqualTo(feign.Logger.Level.BASIC);
        org.assertj.core.api.Assertions.assertThatIllegalArgumentException()
                .isThrownBy(() -> config.serverCloudRequestInterceptor(" "));
    }
}
