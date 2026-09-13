package com.hwymin.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hwymin.common.util.MapperUtils;
import com.hwymin.core.util.EncryptionUtils;
import lombok.RequiredArgsConstructor;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class CoreConfig {
    
    @Bean
    public ObjectMapper objectMapper() {
        return MapperUtils.getObjectMapper();
    }
    
    /**
     * The default bean name is <i>jasyptStringEncryptor</i>.<br/>
     * But one can also override this by defining property "jasypt.encryptor.bean=encryptorBean"<br>
     * <a href="https://github.com/ulisesbocchio/jasypt-spring-boot">https://github.com/ulisesbocchio/jasypt-spring-boot</a>
     */
    @Bean(name = "jasyptStringEncryptor")
    public StringEncryptor stringEncryptor() {
        return EncryptionUtils.SIMPLE_ENCRYPTOR;
    }
}
