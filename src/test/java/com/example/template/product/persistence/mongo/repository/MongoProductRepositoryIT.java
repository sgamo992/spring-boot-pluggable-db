package com.example.template.product.persistence.mongo.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.example.template.config.DatabaseProfiles;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.ProductRepository;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.persistence.ProductRepositoryContract;
import java.math.BigDecimal;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.bson.BsonBinarySubType;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Runs the contract on {@link MongoProductRepository} with a real MongoDB, and verifies what is
 * specific to it: transactions, which need a replica set, and the types of the stored fields.
 */
@SpringBootTest(webEnvironment = WebEnvironment.NONE)
@ActiveProfiles(DatabaseProfiles.MONGO)
@Testcontainers
class MongoProductRepositoryIT extends ProductRepositoryContract {

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:8.0").withReplicaSet();

    @Autowired
    private ProductRepository repository;

    @Autowired
    private ProductMongoRepository mongoRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private TransactionalSaver transactionalSaver;

    @Override
    protected ProductRepository repository() {
        return repository;
    }

    @Override
    protected void clearStorage() {
        // Not a drop of the collection, which would also remove the unique index
        mongoRepository.deleteAll();
    }

    @Test
    void repositoryIsTheMongoAdapter() {
        assertThat(repository).isInstanceOf(MongoProductRepository.class);
    }

    @Test
    void failedTransactionLeavesNothingBehind() {
        var existing = repository.save(product("SKU-1"));
        var first = product("SKU-2");
        var duplicate = product(existing.sku());

        assertThatExceptionOfType(DuplicateSkuException.class)
                .isThrownBy(() -> transactionalSaver.saveAll(first, duplicate));

        assertThat(repository.findById(first.id())).isEmpty();
    }

    @Test
    void updateConflictingWithAnotherTransactionIsRejected() {
        var saved = repository.save(product("SKU-1"));

        assertThatExceptionOfType(ConcurrentUpdateException.class).isThrownBy(() -> inTransaction(() -> {
            var read = repository.findById(saved.id()).orElseThrow();
            inTransaction(() -> repository.save(saved.withDetails("Other change", saved.price())));
            repository.save(read.withDetails("My change", read.price()));
        }));

        assertThat(repository.findById(saved.id())).map(Product::name).contains("Other change");
    }

    @Test
    void insertConflictingWithAnotherTransactionIsRejected() {
        var mine = product("SKU-1");

        assertThatExceptionOfType(DuplicateSkuException.class).isThrownBy(() -> inTransaction(() -> {
            repository.findById(mine.id());
            inTransaction(() -> repository.save(product("SKU-1")));
            repository.save(mine);
        }));

        assertThat(repository.findById(mine.id())).isEmpty();
    }

    @Test
    void fieldsAreStoredWithPortableTypes() {
        repository.save(product("SKU-1"));

        var stored = mongoTemplate.getCollection("products").withDocumentClass(BsonDocument.class).find().first();

        assertThat(stored).isNotNull();
        assertThat(stored.getBinary("_id").getType()).isEqualTo(BsonBinarySubType.UUID_STANDARD.getValue());
        assertThat(stored.get("price").isDecimal128()).isTrue();
    }

    private void inTransaction(Runnable action) {
        var template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.executeWithoutResult(status -> action.run());
    }

    private static Product product(String sku) {
        return Product.create(sku, "Product " + sku, new BigDecimal("19.90"));
    }

    /**
     * Saves several products in one transaction. It relies on the annotation, so that the rollback
     * test fails if {@code @Transactional} has no effect.
     */
    @RequiredArgsConstructor
    static class TransactionalSaver {

        private final ProductRepository repository;

        @Transactional
        public void saveAll(Product... products) {
            Stream.of(products).forEach(repository::save);
        }
    }

    /**
     * Registers the beans used only by this test.
     */
    @TestConfiguration
    static class Config {

        @Bean
        TransactionalSaver transactionalSaver(ProductRepository repository) {
            return new TransactionalSaver(repository);
        }
    }
}
