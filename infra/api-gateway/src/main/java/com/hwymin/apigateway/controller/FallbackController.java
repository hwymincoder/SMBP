package com.hwymin.apigateway.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
public class FallbackController {

    private static final Logger log = LoggerFactory.getLogger(FallbackController.class);

    @RequestMapping("/fallback")
    public Mono<ResponseEntity<Map<String, String>>> contactSupport(ServerWebExchange exchange) {
        // Circuit breaker nuốt exception gốc rồi forward sang đây; không log thì không ai biết vì sao 503.
        Throwable cause = exchange.getAttribute(ServerWebExchangeUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR);
        log.warn("Fallback for {} {}: {}", exchange.getRequest().getMethod(), originalPath(exchange),
                cause == null ? "unknown cause" : cause.toString());
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("code", "SERVICE_UNAVAILABLE", "message", "service is unavailable, try again later")));
    }

    private static String originalPath(ServerWebExchange exchange) {
        var uris = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR);
        return uris instanceof java.util.Set<?> set && !set.isEmpty()
                ? set.iterator().next().toString() : exchange.getRequest().getPath().value();
    }

}
