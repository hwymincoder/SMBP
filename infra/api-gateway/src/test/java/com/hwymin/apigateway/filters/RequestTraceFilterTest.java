package com.hwymin.apigateway.filters;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestTraceFilterTest {

    private final RequestTraceFilter filter = new RequestTraceFilter(new FilterUtility());

    @Test
    void existingCorrelationIdReachesDownstreamAndResponseBeforeCommit() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/posts")
                        .header(FilterUtility.CORRELATION_ID, "test-correlation-id"));
        assertCorrelationId(exchange, "test-correlation-id");
    }

    @Test
    void missingCorrelationIdIsGeneratedOnceForDownstreamAndResponse() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/posts"));
        String generated = assertCorrelationId(exchange, null);
        assertThat(UUID.fromString(generated)).isNotNull();
    }

    @Test
    void downstreamResponseCannotReplaceGatewayCorrelationId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/posts")
                        .header(FilterUtility.CORRELATION_ID, "gateway-id"));
        AtomicReference<String> idAtCommit = new AtomicReference<>();
        GatewayFilterChain chain = currentExchange -> {
            currentExchange.getResponse().getHeaders().set(FilterUtility.CORRELATION_ID, "downstream-id");
            currentExchange.getResponse().beforeCommit(() -> {
                idAtCommit.set(currentExchange.getResponse().getHeaders()
                        .getFirst(FilterUtility.CORRELATION_ID));
                return Mono.empty();
            });
            return currentExchange.getResponse().setComplete();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(idAtCommit).hasValue("gateway-id");
    }

    private String assertCorrelationId(MockServerWebExchange exchange, String expected) {
        AtomicReference<String> downstreamId = new AtomicReference<>();
        AtomicReference<String> idAtCommit = new AtomicReference<>();
        GatewayFilterChain chain = currentExchange -> {
            downstreamId.set(currentExchange.getRequest().getHeaders().getFirst(FilterUtility.CORRELATION_ID));
            currentExchange.getResponse().beforeCommit(() -> {
                idAtCommit.set(currentExchange.getResponse().getHeaders()
                        .getFirst(FilterUtility.CORRELATION_ID));
                return Mono.empty();
            });
            return currentExchange.getResponse().setComplete();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(downstreamId.get()).isNotBlank();
        assertThat(idAtCommit).hasValue(downstreamId.get());
        if (expected != null) {
            assertThat(downstreamId).hasValue(expected);
        }
        return downstreamId.get();
    }
}
