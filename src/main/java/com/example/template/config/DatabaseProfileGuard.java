package com.example.template.config;

import java.util.stream.Stream;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Stops the startup unless exactly one database profile is active, so the application never
 * connects to a database that was not explicitly chosen.
 *
 * <p>It runs before any bean is created and is registered in {@code META-INF/spring.factories}.
 */
public class DatabaseProfileGuard implements EnvironmentPostProcessor, Ordered {

    /**
     * Checks the active profiles.
     *
     * @param environment environment with the active profiles already resolved
     * @param application application being started
     * @throws IllegalStateException if none or more than one database profile is active
     */
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        var activeProfiles = Stream.of(environment.getActiveProfiles()).distinct().toList();
        var databaseProfiles = activeProfiles.stream().filter(DatabaseProfiles.ALL::contains).toList();
        if (databaseProfiles.size() != 1) {
            throw new IllegalStateException(
                    "Exactly one database profile must be active. Allowed: %s. Database profiles found: %s. Active profiles: %s. Example: --spring.profiles.active=local,%s"
                            .formatted(DatabaseProfiles.ALL, databaseProfiles, activeProfiles, DatabaseProfiles.POSTGRES));
        }
    }

    /**
     * Returns the lowest precedence, because profiles activated by configuration files are known only
     * after those files have been read.
     *
     * @return the order of this post processor
     */
    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
