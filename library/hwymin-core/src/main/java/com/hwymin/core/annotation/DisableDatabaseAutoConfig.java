package com.hwymin.core.annotation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Component;

import java.lang.annotation.*;

/**
 * @author Hà Văn Huy
 * @since 15/05/2026
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@Component
@Import({DisableDatabaseAutoConfig.ExcludeDatabaseAutoConfig.class})
public @interface DisableDatabaseAutoConfig {
    
    /**
     * Excludes the database auto-configurations by <b>class name</b> ({@code excludeName}), not by class literal
     * ({@code exclude}).
     * <p>
     * Since Spring Boot 4 these classes no longer live in {@code spring-boot-autoconfigure}; each one sits in its own
     * module ({@code spring-boot-jdbc}, {@code spring-boot-hibernate}, {@code spring-boot-data-jpa},
     * {@code spring-boot-flyway}, {@code spring-boot-liquibase}). Referencing them as class literals would keep
     * type-safety, but it would force those modules onto the classpath of <b>every</b> consumer of hwymin-core -
     * exactly what this annotation exists to avoid. {@code excludeName} does not require the class to be present
     * (Boot only validates excluded names that ARE on the classpath).
     * <p>
     * The trade-off: a misspelled name is silently ignored. The names below were taken from the Spring Boot
     * 4.0.6 jars; re-check them on every Spring Boot upgrade ({@code JpaRepositoriesAutoConfiguration} was already
     * renamed to {@code DataJpaRepositoriesAutoConfiguration}).
     */
    @EnableAutoConfiguration(excludeName = {
            // JDBC / DataSource
            "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
            "org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration",
            "org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration",
            "org.springframework.boot.jdbc.autoconfigure.JndiDataSourceAutoConfiguration",
            
            // JPA
            "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
            "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
            
            // Migrations
            "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration",
            "org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration"
    })
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    final class ExcludeDatabaseAutoConfig {
    }
}
