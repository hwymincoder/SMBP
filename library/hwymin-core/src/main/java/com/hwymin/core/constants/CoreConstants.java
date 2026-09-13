package com.hwymin.core.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CoreConstants {
    
    /**
     * Swagger/OpenAPI endpoints to exclude from request logging.
     */
    public static final String[] SWAGGER_WHITELIST = {
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/v3/api-docs.yaml",
            "/v3/api-docs/*.yaml",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/swagger-resources/**",
            "/webjars/**"
    };
    
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Language {
        public static final String EN = "en";
        public static final String VI = "vi";
    }
    
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class User {
        public static final String SYSTEM = "system";
        public static final String ADMIN = "admin";
    }
}
