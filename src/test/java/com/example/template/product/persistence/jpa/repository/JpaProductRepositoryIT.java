package com.example.template.product.persistence.jpa.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.example.template.config.DatabaseProfiles;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.persistence.ProductRepositoryContract;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Runs the contract on {@link JpaProductRepository} with a real PostgreSQL. The context starts only if
 * Hibernate validates the schema created by Flyway.
 */
@SpringBootTest(webEnvironment = WebEnvironment.NONE)
@ActiveProfiles(DatabaseProfiles.POSTGRES)
@Testcontainers
class JpaProductRepositoryIT extends ProductRepositoryContract {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @Autowired
    private ProductRepository repository;

    @Autowired
    private ProductJpaRepository jpaRepository;

    @Override
    protected ProductRepository repository() {
        return repository;
    }

    @Override
    protected void clearStorage() {
        jpaRepository.deleteAllInBatch();
    }

    @Test
    void repositoryIsTheJpaAdapter() {
        assertThat(repository).isInstanceOf(JpaProductRepository.class);
    }

    @Test
    void violationsNotDefinedByThePortArePropagatedUnchanged() {
        var nameTooLong = Product.create("SKU-1", "x".repeat(201), new BigDecimal("1.00"));

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> repository.save(nameTooLong));
    }
}
