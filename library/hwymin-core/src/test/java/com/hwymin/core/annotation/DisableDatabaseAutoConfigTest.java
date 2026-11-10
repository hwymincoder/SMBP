package com.hwymin.core.annotation;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class DisableDatabaseAutoConfigTest {

    @Test
    void everyExcludeNameIsARealAutoConfigurationOnThisClasspath() throws ClassNotFoundException {
        String[] names = DisableDatabaseAutoConfig.ExcludeDatabaseAutoConfig.class
                .getAnnotation(EnableAutoConfiguration.class).excludeName();

        assertThat(names).hasSize(8);

        for (String name : names) {
            Class<?> autoConfiguration = Class.forName(name);
            assertThat(autoConfiguration.isAnnotationPresent(AutoConfiguration.class))
                    .as("%s must be an @AutoConfiguration class", name)
                    .isTrue();
        }
    }
}
