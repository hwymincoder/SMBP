package com.hwymin.core.config;

import com.hwymin.core.config.properties.BackendProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Locale;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@Configuration
@RequiredArgsConstructor
public class LocaleConfig {
    
    private final BackendProperties backendProperties;
    
    @Bean
    public LocaleResolver localeResolver() {
        CustomLocaleResolver resolver = new CustomLocaleResolver();
        resolver.setDefaultLocale(Locale.forLanguageTag(backendProperties.getDefaultLocale().replace('_','-')));
        return resolver;
    }
    
    public static class CustomLocaleResolver extends AcceptHeaderLocaleResolver {
        
        @NonNull
        @Override
        public Locale resolveLocale(HttpServletRequest request) {
            // 1. Override via ?lang=xx
            String langParam = request.getParameter("lang");
            if (langParam != null && !langParam.isBlank()) {
                return Locale.forLanguageTag(langParam);
            }
            
            // 2. Header Accept-Language
            return super.resolveLocale(request);
        }
    }
}
