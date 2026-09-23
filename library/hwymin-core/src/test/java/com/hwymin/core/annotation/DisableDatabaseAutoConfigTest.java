package com.hwymin.core.annotation;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the class names listed in {@code excludeName} of {@link DisableDatabaseAutoConfig}.
 * <p>
 * {@code excludeName} does not fail on a name it cannot resolve: a misspelled name, or a class that a newer
 * Spring Boot renamed or moved to another package, is silently ignored and the database auto-configuration
 * is then NOT excluded. This test exists to catch exactly that on a Spring Boot upgrade.
 * <p>
 * It needs no application context, only a classpath on which the excluded classes are present. That is why
 * hwymin-core declares the JPA / Flyway / Liquibase starters with {@code test} scope in its POM.
 * <p>
 * If this test goes red, update the list of names in {@link DisableDatabaseAutoConfig} (look the new name up in
 * the Spring Boot jar), not the test.
 */
class DisableDatabaseAutoConfigTest {

    @Test
    void everyExcludeNameIsARealAutoConfigurationOnThisClasspath() throws ClassNotFoundException {
        String[] names = DisableDatabaseAutoConfig.ExcludeDatabaseAutoConfig.class
                .getAnnotation(EnableAutoConfiguration.class).excludeName();

        // Update this number together with the annotation when a database auto-configuration is added or removed.
        assertThat(names).hasSize(8);

        for (String name : names) {
            Class<?> autoConfiguration = Class.forName(name); // a typo or a moved class -> ClassNotFoundException
            assertThat(autoConfiguration.isAnnotationPresent(AutoConfiguration.class))
                    .as("%s must be an @AutoConfiguration class", name)
                    .isTrue();
        }
    }
}
