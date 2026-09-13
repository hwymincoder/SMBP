package com.hwymin.core.handler;

import com.hwymin.core.config.properties.RestClientProperties;
import com.hwymin.core.util.ApplicationContextUtils;
import org.springframework.http.HttpStatusCode;
import org.springframework.lang.NonNull;
import org.springframework.web.client.DefaultResponseErrorHandler;

import java.util.Set;

/**
 * @author Hà Văn Huy
 * @since 18/05/2026
 */
public class GlobalRestClientErrorHandler extends DefaultResponseErrorHandler {
    
    private final Set<Integer> nonErrorStatuses;
    
    public GlobalRestClientErrorHandler() {
        RestClientProperties restClientProperties = ApplicationContextUtils.getBean(RestClientProperties.class);
        nonErrorStatuses = restClientProperties.getNonErrorStatuses();
    }
    
    @Override
    protected boolean hasError(@NonNull HttpStatusCode statusCode) {
        return !nonErrorStatuses.contains(statusCode.value()) && super.hasError(statusCode);
    }
}
