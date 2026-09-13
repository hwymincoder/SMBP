package com.hwymin.core.config;

import com.hwymin.core.config.properties.BackendProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@Configuration
@RequiredArgsConstructor
public class MessageConfig {
    
    private final BackendProperties backendProperties;
    
    @Bean
    public MessageSource messageSource() {
        List<String> baseNames = backendProperties.getMessageBasenames();
        if (baseNames == null || baseNames.isEmpty()) {
            baseNames = new ArrayList<>();
            baseNames.add("classpath:messages");
        }
        
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasenames(baseNames.toArray(new String[0]));
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setUseCodeAsDefaultMessage(true);
        messageSource.setFallbackToSystemLocale(true);
        
        return messageSource;
    }
}
