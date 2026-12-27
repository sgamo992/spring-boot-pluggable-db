package com.example.template.product.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.within;

import com.example.template.product.domain.PageQuery;
import com.example.template.product.domain.Product;
import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.domain.exception.ProductNotFoundException;
import com.example.template.product.persistence.InMemoryProductRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Verifies the use cases of {@link ProductService} without Spring and without a database.
 */
class ProductServiceTest {

    private static final BigDecimal PRICE = new BigDecimal("19.90");

    private final ProductService service = new ProductService(new InMemoryProductRepository());

    @Test
    void createStoresTheProductWithTheCurrentTime() {
        var created = service.create("SKU-1", "Desk lamp", PRICE);

        assertThat(created.createdAt()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
        assertThat(created.version()).isNotNull();
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void createWithDuplicateSkuIsRejected() {
        service.create("SKU-1", "Desk lamp", PRICE);

        assertThatExceptionOfType(DuplicateSkuException.class)
                .isThrownBy(() -> service.create("SKU-1", "Floor lamp", PRICE));
    }

    @Test
    void searchReturnsTheRequestedPage() {
        service.create("SKU-2", "Floor lamp", PRICE);
        service.create("SKU-1", "Desk lamp", PRICE);
        service.create("SKU-3", "Chair", PRICE);

        var result = service.search("lamp", new PageQuery(0, 1));

        assertThat(result.items()).extracting(Product::sku).containsExactly("SKU-1");
        assertThat(result.total()).isEqualTo(2);
    }

    @Test
    void updateChangesOnlyTheDetails() {
        var created = service.create("SKU-1", "Desk lamp", PRICE);

        var updated = service.update(created.id(), "Floor lamp", new BigDecimal("25.50"), created.version());

        assertThat(updated).usingRecursiveComparison().ignoringFields("version")
                .isEqualTo(created.withDetails("Floor lamp", new BigDecimal("25.50")));
        assertThat(service.get(created.id())).isEqualTo(updated);
    }

    @Test
    void updateWithOutdatedVersionIsRejected() {
        var created = service.create("SKU-1", "Desk lamp", PRICE);
        var updated = service.update(created.id(), "First change", PRICE, created.version());

        assertThatExceptionOfType(ConcurrentUpdateException.class)
                .isThrownBy(() -> service.update(created.id(), "Second change", PRICE, created.version()));

        assertThat(service.get(created.id())).isEqualTo(updated);
    }

    @Test
    void deletedProductIsNoLongerFound() {
        var created = service.create("SKU-1", "Desk lamp", PRICE);

        service.delete(created.id());

        assertNotFound(created.id());
    }

    @Test
    void operationsOnUnknownProductAreRejected() {
        assertNotFound(UUID.randomUUID());
    }

    private void assertNotFound(UUID id) {
        assertThatExceptionOfType(ProductNotFoundException.class).isThrownBy(() -> service.get(id))
                .withMessageContaining(id.toString());
        assertThatExceptionOfType(ProductNotFoundException.class)
                .isThrownBy(() -> service.update(id, "Name", PRICE, 0));
        assertThatExceptionOfType(ProductNotFoundException.class).isThrownBy(() -> service.delete(id));
    }
}
