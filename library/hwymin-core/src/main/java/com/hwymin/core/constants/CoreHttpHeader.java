package com.hwymin.core.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CoreHttpHeader {
    
    public static final String LANGUAGE = "Accept-Language";
    public static final String TENANT_ID = "X-Tenant-Id";
    public static final String REQUEST_ID = "X-Request-Id";
    public static final String TARGET_SERVICE = "X-Target-Service";
}
