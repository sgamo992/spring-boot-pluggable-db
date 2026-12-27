package com.example.template.config;

import com.example.template.TemplateApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * Registers the MongoDB repositories of the whole application, and enables transactions, when MongoDB
 * is the selected database.
 */
@Configuration
@Profile(DatabaseProfiles.MONGO)
@EnableMongoRepositories(basePackageClasses = TemplateApplication.class)
class MongoPersistenceConfig {

    /**
     * Creates the transaction manager. Spring Boot does not provide one for MongoDB, and without it
     * {@code @Transactional} would be silently ignored.
     *
     * @param databaseFactory factory of the database the transactions work on
     * @return the transaction manager
     */
    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }
}
