package com.hwymin.core.handler;

import com.hwymin.common.model.response.ApiResponse;
import com.hwymin.common.util.DateTimeUtils;
import com.hwymin.core.constants.RequestLoggingConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.time.LocalDateTime;

/**
 * @author Hà Văn Huy
 * @since 15/05/2026
 */
@RestControllerAdvice
@ConditionalOnProperty(
        prefix = "backend.response",
        name = "enrich-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class ApiResponseEnricherAdvice implements ResponseBodyAdvice<Object> {
    
    @Override
    public boolean supports(@NonNull MethodParameter returnType, @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }
    
    @Override
    public Object beforeBodyWrite(Object body,
                                  @NonNull MethodParameter returnType,
                                  @NonNull MediaType selectedContentType,
                                  @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @NonNull ServerHttpRequest request,
                                  @NonNull ServerHttpResponse response) {
        if (request instanceof ServletServerHttpRequest servletServerHttpRequest) {
            // Case 1: Controller returns ApiResponse<?> directly
            if (body instanceof ApiResponse<?> api) {
                enrich(api, servletServerHttpRequest.getServletRequest());
                return api;
            }
            
            // Case 2: Controller returns ResponseEntity<ApiResponse<?>>
            if (body instanceof ResponseEntity<?> entity) {
                Object inner = entity.getBody();
                if (inner instanceof ApiResponse<?> api) {
                    enrich(api, servletServerHttpRequest.getServletRequest());
                }
                return entity;
            }
        }
        
        return body;
    }
    
    private void enrich(ApiResponse<?> api, HttpServletRequest request) {
        String requestId = (String) request.getAttribute(RequestLoggingConstants.REQUEST_ID_ATTRIBUTE);
        Long startTime = (Long) request.getAttribute(RequestLoggingConstants.START_TIME_ATTRIBUTE);
        
        LocalDateTime now = LocalDateTime.now();
        long endTime = DateTimeUtils.toMillis(now);
        Long duration = (startTime != null) ? (endTime - startTime) : null;
        
        String path = request.getRequestURI();
        String qs = request.getQueryString();
        if (qs != null && !qs.isEmpty()) {
            path = path + "?" + qs;
        }
        
        // Mutate the response object
        api.setRequestId(requestId);
        api.setStartTime(startTime);
        api.setEndTime(endTime);
        api.setDuration(duration);
        api.setTimestamp(now);
        api.setPath(path);
    }
}
