package com.example.template.config;

import com.example.template.TemplateApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Registers the JPA repositories of the whole application when PostgreSQL is the selected database.
 */
@Configuration
@Profile(DatabaseProfiles.POSTGRES)
@EnableJpaRepositories(basePackageClasses = TemplateApplication.class)
class JpaPersistenceConfig {
}
